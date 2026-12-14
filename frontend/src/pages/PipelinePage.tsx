import { useState } from 'react';
import { useCancelJob, useSubmitPipeline, useTools, useUploadFiles } from '../api/queries';
import type { FileDto, InputKind } from '../api/types';
import { Dropzone } from '../components/Dropzone';
import { ErrorMessage } from '../components/ErrorMessage';
import { FileList } from '../components/FileList';
import { JobProgress } from '../components/JobProgress';
import { Loading } from '../components/Loading';
import { PipelineStepList } from '../components/PipelineStepList';
import { Section } from '../components/Section';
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
  const { data: job, error: jobError } = useJobEvents(jobId);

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
    upload.reset();
    submit.reset();
    cancel.reset();
  };

  const error =
    (upload.error && errorText(upload.error)) ??
    (submit.error && errorText(submit.error)) ??
    (jobError && `Lost track of the job: ${errorText(jobError)}`);

  return (
    <div className="workspace--narrow">
      <div className="page-head">
        <div>
          <h1 className="page-title">Pipeline builder</h1>
          <p className="page-intro">
            Chain tools into one job. Each step works on the output of the step before it.
          </p>
        </div>
      </div>

      {isPending && <Loading what="tools" />}
      {toolsError && (
        <div className="mb-4">
          <ErrorMessage message={`Could not load tools: ${errorText(toolsError)}`} />
        </div>
      )}

      <Section index={1} title="Steps">
        <PipelineStepList steps={steps} disabled={running} onChange={setSteps} />
        <div className="flex flex-wrap items-end gap-3">
          <label className="field-label mb-0">
            Add a step
            <select
              value={choice}
              onChange={(e) => setChoice(e.target.value)}
              disabled={running || !tools || steps.length >= MAX_PIPELINE_STEPS}
              className="field-input mt-1.5 w-64"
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
            className="pill-btn-secondary"
          >
            Add step
          </button>
        </div>
      </Section>

      <Section index={2} title="Files">
        <Dropzone
          inputKind={inputKind}
          multiple
          disabled={running || upload.isPending}
          onFiles={(dropped) =>
            upload.mutate(dropped, { onSuccess: (uploaded) => setFiles([...files, ...uploaded]) })
          }
        />
        <p className="hint">
          {upload.isPending ? 'Uploading…' : 'The first step decides how many files it needs.'}
        </p>
        <FileList
          files={files}
          reorderable
          disabled={running}
          onReorder={setFiles}
          onRemove={(id) => setFiles(files.filter((f) => f.id !== id))}
        />
      </Section>

      {showProblem && problem && (
        <div className="mt-4">
          <ErrorMessage message={problem} />
        </div>
      )}
      {error && (
        <div className="mt-4">
          <ErrorMessage message={error} />
        </div>
      )}

      <div className="action-bar">
        <button
          type="button"
          onClick={handleRun}
          disabled={running || submit.isPending || upload.isPending}
          className="pill-btn"
        >
          {submit.isPending ? 'Submitting…' : 'Run pipeline'}
        </button>
        {jobId && !running && (
          <button type="button" onClick={handleReset} className="pill-btn-secondary">
            Start over
          </button>
        )}
      </div>

      {job && (
        <div className="mt-6">
          <JobProgress
            job={job}
            toolNames={names}
            onCancel={() => cancel.mutate(job.id)}
            cancelling={cancel.isPending}
            cancelError={cancel.error ? errorText(cancel.error) : null}
          />
        </div>
      )}
    </div>
  );
}
