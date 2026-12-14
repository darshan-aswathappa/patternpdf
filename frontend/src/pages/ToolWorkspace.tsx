import { useState } from 'react';
import { useCancelJob, useSubmitJob, useUploadFiles } from '../api/queries';
import type { FileDto, ToolDescriptor } from '../api/types';
import { Dropzone } from '../components/Dropzone';
import { ErrorMessage } from '../components/ErrorMessage';
import { errorText } from '../lib/errors';
import { FileList } from '../components/FileList';
import { JobProgress } from '../components/JobProgress';
import { OptionsForm } from '../components/OptionsForm';
import { Section } from '../components/Section';
import { useJobEvents } from '../hooks/useJobEvents';
import { isTerminal } from '../hooks/useJobStatus';
import { firstMissingRequired, initialValues, toRequestOptions } from '../lib/options';

function inputHint(tool: ToolDescriptor): string {
  if (tool.minInputs === tool.maxInputs) return `Needs exactly ${tool.minInputs} file(s).`;
  return `Needs ${tool.minInputs}–${tool.maxInputs} files.`;
}

export function ToolWorkspace({ tool }: { tool: ToolDescriptor }) {
  const [files, setFiles] = useState<FileDto[]>([]);
  const [values, setValues] = useState(() => initialValues(tool.options));
  const [jobId, setJobId] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const upload = useUploadFiles(tool.inputKind === 'PROTECTED_PDF');
  const submit = useSubmitJob();
  const cancel = useCancelJob();
  const { data: job, error: jobError } = useJobEvents(jobId);

  const running = jobId !== null && !isTerminal(job);
  const multiple = tool.maxInputs > 1;

  const handleFiles = (dropped: File[]) => {
    setFormError(null);
    const base = multiple ? files : [];
    if (base.length + dropped.length > tool.maxInputs) {
      setFormError(`Too many files: ${tool.name} accepts at most ${tool.maxInputs}.`);
      return;
    }
    upload.mutate(dropped, { onSuccess: (uploaded) => setFiles([...base, ...uploaded]) });
  };

  const handleRun = () => {
    setFormError(null);
    if (files.length < tool.minInputs) {
      setFormError(`Add at least ${tool.minInputs} file(s) first.`);
      return;
    }
    const missing = firstMissingRequired(tool.options, values);
    if (missing) {
      setFormError(`"${missing}" is required.`);
      return;
    }
    cancel.reset();
    submit.mutate(
      {
        type: tool.type,
        inputFileIds: files.map((f) => f.id),
        options: toRequestOptions(tool.options, values),
      },
      { onSuccess: (created) => setJobId(created.id) },
    );
  };

  const handleReset = () => {
    setFiles([]);
    setValues(initialValues(tool.options));
    setJobId(null);
    setFormError(null);
    upload.reset();
    submit.reset();
    cancel.reset();
  };

  const error =
    formError ??
    (upload.error && errorText(upload.error)) ??
    (submit.error && errorText(submit.error)) ??
    (jobError && `Lost track of the job: ${errorText(jobError)}`);

  return (
    <div>
      <Section index={1} title="Files">
        <Dropzone
          inputKind={tool.inputKind}
          multiple={multiple}
          disabled={running || upload.isPending}
          onFiles={handleFiles}
        />
        <p className="hint">
          {upload.isPending ? 'Uploading…' : inputHint(tool)}
          {multiple && files.length > 1 ? ' Drag rows to change the order.' : ''}
        </p>
        <FileList
          files={files}
          reorderable={multiple}
          disabled={running}
          onReorder={setFiles}
          onRemove={(id) => setFiles(files.filter((f) => f.id !== id))}
        />
      </Section>

      <Section index={2} title="Options">
        <OptionsForm
          options={tool.options}
          values={values}
          disabled={running}
          onChange={(name, value) => setValues({ ...values, [name]: value })}
        />
      </Section>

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
          {submit.isPending ? 'Submitting…' : `Run ${tool.name}`}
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
            onCancel={() => cancel.mutate(job.id)}
            cancelling={cancel.isPending}
            cancelError={cancel.error ? errorText(cancel.error) : null}
          />
        </div>
      )}
    </div>
  );
}
