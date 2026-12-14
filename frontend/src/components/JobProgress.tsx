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
    <section aria-live="polite" className="panel space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3">
          <span className={`status-badge status-badge--${job.status.toLowerCase()}`}>
            {STATUS_LABEL[job.status]}
          </span>
          {step && <span className="muted">{step}</span>}
        </div>
        <span className="section-index">{progress}%</span>
      </div>
      <div
        role="progressbar"
        aria-valuenow={progress}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label="Job progress"
        className="progress-track"
      >
        <div
          className={`progress-fill progress-fill--${job.status.toLowerCase()}`}
          style={{ width: `${progress}%` }}
        />
      </div>
      {job.status === 'QUEUED' && <p className="hint">Waiting for a free worker…</p>}
      {job.status === 'CANCELLED' && <p className="hint">This job was cancelled.</p>}
      {cancellable && (
        <button
          type="button"
          onClick={onCancel}
          disabled={cancelling}
          className="pill-btn-secondary pill-btn--sm"
        >
          {cancelling ? 'Cancelling…' : 'Cancel'}
        </button>
      )}
      {cancelError && <ErrorMessage message={cancelError} />}
      {job.status === 'FAILED' && <ErrorMessage message={job.errorMessage ?? 'The job failed.'} />}
      {job.status === 'COMPLETED' && job.cached && (
        <p className="note-success">
          Served instantly from cache: the same files and options were processed before.
        </p>
      )}
      {job.status === 'COMPLETED' && (
        <ul className="stack">
          {job.outputFiles.map((file) => (
            <DownloadButton key={file.id} file={file} />
          ))}
        </ul>
      )}
    </section>
  );
}
