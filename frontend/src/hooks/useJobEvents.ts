import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { api, jobEventsUrl } from '../api/client';
import { queryKeys } from '../api/queries';
import type { JobDto, JobProgressEvent } from '../api/types';
import { JOB_POLL_INTERVAL_MS, isTerminal } from './useJobStatus';

const FINISHING_EVENTS = ['completed', 'failed', 'cancelled'] as const;

/**
 * Live job status over Server-Sent Events (GET /api/jobs/{id}/events).
 *
 * Pattern: Observer — Role: ConcreteObserver (subject: the server's job event stream)
 * Why: the component subscribes once and is told about every change, instead of asking every second.
 * Each event is written into the TanStack Query cache, so any component reading the job re-renders.
 * The stream's first event is a full snapshot, so no request is made while the stream works; if it
 * cannot be opened at all, the hook falls back to the Phase 1 polling behaviour.
 */
export function useJobEvents(jobId: string | null) {
  const client = useQueryClient();
  const [streamFailed, setStreamFailed] = useState(false);

  const query = useQuery({
    queryKey: queryKeys.job(jobId ?? 'none'),
    queryFn: () => api.getJob(jobId as string),
    enabled: jobId !== null && streamFailed,
    refetchInterval: (q) =>
      streamFailed && !isTerminal(q.state.data) ? JOB_POLL_INTERVAL_MS : false,
  });

  useEffect(() => {
    if (jobId === null) return undefined;
    setStreamFailed(false);
    if (typeof EventSource === 'undefined') {
      setStreamFailed(true);
      return undefined;
    }
    const key = queryKeys.job(jobId);
    const source = new EventSource(jobEventsUrl(jobId));
    const patch = (fields: Partial<JobDto>) =>
      client.setQueryData<JobDto>(key, (previous) =>
        previous ? { ...previous, ...fields } : previous,
      );

    source.addEventListener('snapshot', (event) => {
      const job = JSON.parse((event as MessageEvent<string>).data) as JobDto;
      client.setQueryData(key, job);
      if (isTerminal(job)) source.close();
    });
    source.addEventListener('started', () => patch({ status: 'PROCESSING' }));
    source.addEventListener('progress', (event) => {
      const progress = JSON.parse((event as MessageEvent<string>).data) as JobProgressEvent;
      client.setQueryData<JobDto>(key, (previous) =>
        previous
          ? {
              ...previous,
              status: 'PROCESSING',
              progress: Math.max(previous.progress, progress.percent),
              currentStep: progress.step,
              totalSteps: progress.totalSteps,
              stepType: progress.stepType,
            }
          : previous,
      );
    });
    FINISHING_EVENTS.forEach((name) =>
      source.addEventListener(name, () => {
        // the stream is over; fetch the final job once to get output files and messages
        source.close();
        void api
          .getJob(jobId)
          .then((job) => client.setQueryData(key, job))
          .catch(() => setStreamFailed(true));
      }),
    );
    source.onerror = () => {
      if (source.readyState === EventSource.CLOSED) setStreamFailed(true);
    };
    return () => source.close();
  }, [jobId, client]);

  return query;
}
