import { useEffect, useState } from 'react';
import { api, jobEventsUrl } from '../api/client';
import type { JobDto, TraceStep } from '../api/types';
import { mergeSteps } from '../lib/trace';
import { isTerminal } from './useJobStatus';

const POLL_MS = 500;
const FINISHING_EVENTS = ['completed', 'failed', 'cancelled'] as const;

export interface PatternTraceState {
  steps: TraceStep[];
  /** True once the job is over and the final trace has been fetched, so no more steps will come. */
  finished: boolean;
}

const EMPTY: PatternTraceState = { steps: [], finished: false };

/**
 * The pattern trace of one demo job, live.
 *
 * Pattern: Observer - Role: ConcreteObserver (subject: the server's job event stream)
 * Why: each `trace` event is one step the server just recorded. Steps from before the stream opened are
 * fetched once from /trace, then merged by seq so a step is never shown twice. If the stream cannot be
 * opened, the hook polls /trace instead.
 */
export function usePatternTrace(jobId: string | null): PatternTraceState {
  const [state, setState] = useState<PatternTraceState>(EMPTY);

  useEffect(() => {
    setState(EMPTY);
    if (jobId === null) return undefined;
    let stopped = false;
    let pollTimer: ReturnType<typeof setInterval> | undefined;
    let source: EventSource | undefined;

    const merge = (incoming: TraceStep[], finished = false) => {
      if (stopped) return;
      setState((previous) => ({
        steps: mergeSteps(previous.steps, incoming),
        finished: previous.finished || finished,
      }));
    };

    const fetchAll = async (finishedAfter: boolean) => {
      try {
        merge(await api.getTrace(jobId), finishedAfter);
      } catch {
        // the next event or poll tries again
      }
    };

    const poll = () => {
      pollTimer = setInterval(() => {
        void api
          .getJob(jobId)
          .then((job) => fetchAll(isTerminal(job)))
          .then(() => undefined)
          .catch(() => undefined);
      }, POLL_MS);
    };

    const stopStream = () => {
      source?.close();
      source = undefined;
    };

    if (typeof EventSource === 'undefined') {
      poll();
    } else {
      source = new EventSource(jobEventsUrl(jobId));
      // steps recorded before the stream opened: do not wait for the stream's first message
      void fetchAll(false);
      source.addEventListener('trace', (event) =>
        merge([JSON.parse((event as MessageEvent<string>).data) as TraceStep]),
      );
      source.addEventListener('snapshot', (event) => {
        const job = JSON.parse((event as MessageEvent<string>).data) as JobDto;
        const over = isTerminal(job);
        void fetchAll(over);
        if (over) stopStream();
      });
      FINISHING_EVENTS.forEach((name) =>
        source?.addEventListener(name, () => {
          stopStream();
          void fetchAll(true);
        }),
      );
      source.onerror = () => {
        if (source?.readyState === EventSource.CLOSED) {
          stopStream();
          if (pollTimer === undefined) poll();
        }
      };
    }

    return () => {
      stopped = true;
      stopStream();
      if (pollTimer !== undefined) clearInterval(pollTimer);
    };
  }, [jobId]);

  return state;
}
