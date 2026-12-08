import { useState } from 'react';
import { useCancelJob, useSubmitPipeline, useTools, useUploadFiles } from '../api/queries';
import type { FileDto, InputKind } from '../api/types';
import { Dropzone } from '../components/Dropzone';
import { ErrorMessage } from '../components/ErrorMessage';
import { FileList } from '../components/FileList';
import { JobProgress } from '../components/JobProgress';
import { PipelineStepList } from '../components/PipelineStepList';
import { useJobEvents } from '../hooks/useJobEvents';
import { isTerminal } from '../hooks/useJobStatus';
import { errorText } from '../lib/errors';
import {
  MAX_PIPELINE_STEPS,
  newStep,
  pipelineProblem,
  toPipelineRequest,
  toolNames,
  type PipelineStep,
} from '../lib/pipeline';

const sectionTitle = 'text-sm font-semibold uppercase tracking-wide text-slate-500';

/** Chain several tools (e.g. Merge → Watermark → Compress → Encrypt) and run them as one job. */
export function PipelinePage() {
  const { data: tools, isPending, error: toolsError } = useTools();
  const [files, setFiles] = useState<FileDto[]>([]);
  const [steps, setSteps] = useState<PipelineStep[]>([]);
  const [choice, setChoice] = useState('');
  const [jobId, setJobId] = useState<string | null>(null);
  const [showProblem, setShowProblem] = useState(false);

  const inputKind: InputKind = steps[0]?.tool.inputKind ?? 'PDF';
  const upload = useUploadFiles(inputKind === 'PROTECTED_PDF');
  const submit = useSubmitPipeline();
  const cancel = useCancelJob();
  const { data: job } = useJobEvents(jobId);

  const running = jobId !== null && !isTerminal(job);
  const problem = pipelineProblem(steps, files.length);
  const names = toolNames(tools);

  const addStep = () => {
    const tool = tools?.find((t) => t.type === choice);
    if (!tool) return;
    setSteps([...steps, newStep(tool)]);
    setChoice('');
  };

  const handleRun = () => {
    setShowProblem(true);
    if (problem) return;
    cancel.reset();
    submit.mutate(
      toPipelineRequest(
        files.map((f) => f.id),
        steps,
      ),
      { onSuccess: (created) => setJobId(created.id) },
    );
  };

  const handleReset = () => {
    setFiles([]);
    setJobId(null);
    setShowProblem(false);
    submit.reset();
    cancel.reset();
  };

  const error =
    (upload.error && errorText(upload.error)) ?? (submit.error && errorText(submit.error));

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-900">Pipeline builder</h1>
        <p className="mt-1 text-sm text-slate-600">
          Chain tools into one job. Each step works on the output of the step before it.
        </p>
      </header>

      {isPending && <p className="text-sm text-slate-500">Loading tools…</p>}
      {toolsError && <ErrorMessage message={`Could not load tools: ${errorText(toolsError)}`} />}

      <section className="space-y-3">
        <h2 className={sectionTitle}>1. Steps</h2>
        <PipelineStepList steps={steps} disabled={running} onChange={setSteps} />
        <div className="flex flex-wrap items-end gap-3">
          <label className="text-sm font-medium text-slate-700">
            Add a step
            <select
              value={choice}
              onChange={(e) => setChoice(e.target.value)}
              disabled={running || !tools || steps.length >= MAX_PIPELINE_STEPS}
              className="mt-1 block w-64 rounded-md border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">Choose a tool…</option>
              {tools?.map((tool) => (
                <option key={tool.type} value={tool.type}>
                  {tool.name}
                </option>
              ))}
            </select>
          </label>
          <button
            type="button"
            onClick={addStep}
            disabled={choice === '' || running}
            className="rounded-md border border-slate-300 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50 disabled:opacity-60"
          >
            Add step
          </button>
        </div>
      </section>

      <section className="space-y-3">
        <h2 className={sectionTitle}>2. Files</h2>
        <Dropzone
          inputKind={inputKind}
          multiple
          disabled={running || upload.isPending}
          onFiles={(dropped) =>
            upload.mutate(dropped, { onSuccess: (uploaded) => setFiles([...files, ...uploaded]) })
          }
        />
        <p className="text-xs text-slate-500">
          {upload.isPending ? 'Uploading…' : 'The first step decides how many files it needs.'}
        </p>
        <FileList
          files={files}
          reorderable
          disabled={running}
          onReorder={setFiles}
          onRemove={(id) => setFiles(files.filter((f) => f.id !== id))}
        />
      </section>

      {showProblem && problem && <ErrorMessage message={problem} />}
      {error && <ErrorMessage message={error} />}

      <div className="flex gap-3">
        <button
          type="button"
          onClick={handleRun}
          disabled={running || submit.isPending || upload.isPending}
          className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-60"
        >
          {submit.isPending ? 'Submitting…' : 'Run pipeline'}
        </button>
        {jobId && !running && (
          <button
            type="button"
            onClick={handleReset}
            className="rounded-md border border-slate-300 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
          >
            Start over
          </button>
        )}
      </div>

      {job && (
        <JobProgress
          job={job}
          toolNames={names}
          onCancel={() => cancel.mutate(job.id)}
          cancelling={cancel.isPending}
          cancelError={cancel.error ? errorText(cancel.error) : null}
        />
      )}
    </div>
  );
}
