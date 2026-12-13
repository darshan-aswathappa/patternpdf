import type { JobDto } from '../../api/types';

const LABEL: Record<JobDto['status'], string> = {
  QUEUED: 'Queued',
  PROCESSING: 'Processing',
  COMPLETED: 'Completed',
  FAILED: 'Failed',
  CANCELLED: 'Cancelled',
};

/** The real job's status, so it is clear the replay below comes from a run that actually happened. */
export function RunStatus({ job }: { job: JobDto }) {
  const status = job.status.toLowerCase();
  return (
    <div className="run-status" aria-live="polite">
      <span className={`status-badge status-badge--${status}`}>{LABEL[job.status]}</span>
      <span className="muted">
        {job.type === 'pipeline' ? 'pipeline job' : `${job.type} job`}{' '}
        <code>{job.id.slice(0, 8)}</code>
        {job.rerunOf ? ' (a re-run)' : ''}
      </span>
      {job.status === 'FAILED' && job.errorMessage && (
        <span className="note-error">{job.errorMessage}</span>
      )}
    </div>
  );
}
