import { api } from '../api/client';
import type { JobDto } from '../api/types';
import { isTerminal } from '../hooks/useJobStatus';
import type { SampleFile, Scenario } from './patternScenarios';

const POLL_MS = 250;
const TIMEOUT_MS = 30_000;

async function loadSample(sample: SampleFile): Promise<File> {
  const response = await fetch(sample.path);
  if (!response.ok) throw new Error(`Could not load the sample file ${sample.name}.`);
  return new File([await response.blob()], sample.name, { type: 'application/pdf' });
}

async function waitUntilFinished(jobId: string): Promise<JobDto> {
  const deadline = Date.now() + TIMEOUT_MS;
  while (Date.now() < deadline) {
    const job = await api.getJob(jobId);
    if (isTerminal(job)) return job;
    await new Promise((resolve) => setTimeout(resolve, POLL_MS));
  }
  throw new Error('The first job took too long to finish.');
}

/**
 * Uploads the scenario's sample files and submits the job with tracing switched on. Returns the job whose
 * trace should be shown. For a re-run, a first untraced job is finished before the traced re-run starts.
 */
export async function startScenario(scenario: Scenario): Promise<JobDto> {
  const files = await Promise.all(scenario.files.map(loadSample));
  const uploaded = await api.uploadFiles(files);
  const inputFileIds = uploaded.map((file) => file.id);
  const { action } = scenario;

  if (action.kind === 'pipeline') {
    return api.submitPipeline({ inputFileIds, steps: action.steps }, { trace: true });
  }
  if (action.kind === 'rerun') {
    const first = await api.submitJob(
      { type: action.type, inputFileIds, options: action.options },
      { trace: false },
    );
    const finished = await waitUntilFinished(first.id);
    if (finished.status !== 'COMPLETED') {
      throw new Error(
        finished.errorMessage ?? 'The first job did not complete, so it cannot be re-run.',
      );
    }
    return api.rerunJob(first.id, {}, { trace: true });
  }
  return api.submitJob(
    { type: action.type, inputFileIds, options: action.options },
    { trace: true },
  );
}
