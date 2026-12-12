import { useCallback, useRef, useState } from 'react';
import { errorText } from '../lib/errors';
import { startScenario } from '../lib/demoRun';
import type { Scenario } from '../lib/patternScenarios';

export type RunPhase = 'idle' | 'starting' | 'running' | 'error';

export interface DemoRun {
  phase: RunPhase;
  /** The traced job; null until the server has accepted it. */
  jobId: string | null;
  /** Changes with every run, so views can start fresh. */
  runId: number;
  error: string | null;
  scenarioId: string | null;
  run: (scenario: Scenario) => void;
}

/** Starts a scenario on the real server and remembers which job to watch. */
export function useDemoRun(): DemoRun {
  const [state, setState] = useState<Omit<DemoRun, 'run'>>({
    phase: 'idle',
    jobId: null,
    runId: 0,
    error: null,
    scenarioId: null,
  });

  const latest = useRef(0);

  const run = useCallback((scenario: Scenario) => {
    const runId = ++latest.current;
    setState({ phase: 'starting', jobId: null, runId, error: null, scenarioId: scenario.id });
    // a slower, older run must not overwrite a newer one
    const ifCurrent = (change: (previous: Omit<DemoRun, 'run'>) => Omit<DemoRun, 'run'>) =>
      setState((previous) => (latest.current === runId ? change(previous) : previous));
    startScenario(scenario)
      .then((job) => ifCurrent((previous) => ({ ...previous, phase: 'running', jobId: job.id })))
      .catch((error: unknown) =>
        ifCurrent((previous) => ({ ...previous, phase: 'error', error: errorText(error) })),
      );
  }, []);

  return { ...state, run };
}
