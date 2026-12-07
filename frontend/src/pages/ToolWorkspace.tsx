import { useState } from 'react';
import { useCancelJob, useSubmitJob, useUploadFiles } from '../api/queries';
import type { FileDto, ToolDescriptor } from '../api/types';
import { Dropzone } from '../components/Dropzone';
import { ErrorMessage } from '../components/ErrorMessage';
import { errorText } from '../lib/errors';
import { FileList } from '../components/FileList';
import { JobProgress } from '../components/JobProgress';
import { OptionsForm } from '../components/OptionsForm';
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
  const { data: job } = useJobEvents(jobId);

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
    setJobId(null);
    submit.reset();
    cancel.reset();
  };

  const error =
    formError ??
    (upload.error && errorText(upload.error)) ??
    (submit.error && errorText(submit.error));

  return (
    <div className="space-y-6">
      <section className="space-y-3">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">1. Files</h2>
        <Dropzone
          inputKind={tool.inputKind}
          multiple={multiple}
          disabled={running || upload.isPending}
          onFiles={handleFiles}
        />
        <p className="text-xs text-slate-500">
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
      </section>

      <section className="space-y-3">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">2. Options</h2>
        <OptionsForm
          options={tool.options}
          values={values}
          disabled={running}
          onChange={(name, value) => setValues({ ...values, [name]: value })}
        />
      </section>

      {error && <ErrorMessage message={error} />}

      <div className="flex gap-3">
        <button
          type="button"
          onClick={handleRun}
          disabled={running || submit.isPending || upload.isPending}
          className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-60"
        >
          {submit.isPending ? 'Submitting…' : `Run ${tool.name}`}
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
          onCancel={() => cancel.mutate(job.id)}
          cancelling={cancel.isPending}
          cancelError={cancel.error ? errorText(cancel.error) : null}
        />
      )}
    </div>
  );
}
