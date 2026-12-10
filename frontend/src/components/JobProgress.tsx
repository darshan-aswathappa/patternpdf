import type { JobDto } from '../api/types';
import { describeStep } from '../lib/jobs';
import { DownloadButton } from './DownloadButton';
import { ErrorMessage } from './ErrorMessage';

const STATUS_LABEL: Record<JobDto['status'], string> = {
  QUEUED: 'Queued',
  PROCESSING: 'Processing',
  COMPLETED: 'Completed',
  FAILED: 'Failed',
  CANCELLED: 'Cancelled',
};

const BAR_COLOR: Record<JobDto['status'], string> = {
  QUEUED: 'bg-slate-400',
  PROCESSING: 'bg-indigo-500',
  COMPLETED: 'bg-emerald-500',
  FAILED: 'bg-rose-500',
  CANCELLED: 'bg-slate-400',
};

interface JobProgressProps {
  job: JobDto;
  onCancel: () => void;
  cancelling: boolean;
  cancelError: string | null;
  /** Tool names by type, used to label pipeline steps. */
  toolNames?: Record<string, string>;
}

export function JobProgress({
  job,
  onCancel,
  cancelling,
  cancelError,
  toolNames,
}: JobProgressProps) {
  const progress = Math.max(0, Math.min(100, job.progress));
  const step = describeStep(job, toolNames);
  const cancellable = job.status === 'QUEUED' || job.status === 'PROCESSING';

  return (
    <section
      aria-live="polite"
      className="space-y-3 rounded-lg border border-slate-200 bg-white p-4"
    >
      <div className="flex items-center justify-between text-sm">
        <span className="font-medium text-slate-800">
          {STATUS_LABEL[job.status]}
          {step && <span className="ml-2 font-normal text-slate-600">· {step}</span>}
        </span>
        <span className="tabular-nums text-slate-500">{progress}%</span>
      </div>
      <div
        role="progressbar"
        aria-valuenow={progress}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label="Job progress"
        className="h-2 w-full overflow-hidden rounded-full bg-slate-100"
      >
        <div
          className={`h-full transition-all ${BAR_COLOR[job.status]}`}
          style={{ width: `${progress}%` }}
        />
      </div>
      {cancellable && (
        <button
          type="button"
          onClick={onCancel}
          disabled={cancelling}
          className="rounded-md border border-slate-300 px-3 py-1.5 text-sm text-slate-700 hover:bg-slate-50 disabled:opacity-60"
        >
          {cancelling ? 'Cancelling…' : 'Cancel'}
        </button>
      )}
      {cancelError && <ErrorMessage message={cancelError} />}
      {job.status === 'FAILED' && <ErrorMessage message={job.errorMessage ?? 'The job failed.'} />}
      {job.status === 'COMPLETED' && job.cached && (
        <p className="text-xs text-emerald-700">
          Served instantly from cache: the same files and options were processed before.
        </p>
      )}
      {job.status === 'COMPLETED' && (
        <ul className="space-y-2">
          {job.outputFiles.map((file) => (
            <DownloadButton key={file.id} file={file} />
          ))}
        </ul>
      )}
    </section>
  );
}
