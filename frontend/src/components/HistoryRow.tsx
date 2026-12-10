import { useState } from 'react';
import { useRerunJob } from '../api/queries';
import type { JobDto } from '../api/types';
import { useJobEvents } from '../hooks/useJobEvents';
import { isTerminal } from '../hooks/useJobStatus';
import { errorText } from '../lib/errors';
import { formatDateTime, formatDuration } from '../lib/format';
import { describeStep, jobTitle } from '../lib/jobs';
import { DownloadButton } from './DownloadButton';
import { RerunForm } from './RerunForm';

interface HistoryRowProps {
  job: JobDto;
  toolNames: Record<string, string>;
}

/** One past job. Jobs still running follow the live event stream, like the tool pages. */
export function HistoryRow({ job: listed, toolNames }: HistoryRowProps) {
  const live = useJobEvents(isTerminal(listed) ? null : listed.id).data;
  const job = live ?? listed;
  const rerun = useRerunJob();
  const [askSecrets, setAskSecrets] = useState(false);
  const step = describeStep(job, toolNames);
  const duration = formatDuration(job.startedAt, job.finishedAt);

  const startRerun = () => {
    if (job.secretOptions.length > 0) {
      setAskSecrets(true);
      return;
    }
    rerun.mutate({ id: job.id });
  };

  return (
    <li className="step-card space-y-3">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
        <span className="job-title">{jobTitle(job, toolNames)}</span>
        <span className={`status-badge status-badge--${job.status.toLowerCase()}`}>
          {job.status.toLowerCase()}
          {!isTerminal(job) && ` · ${job.progress}%`}
        </span>
        {job.cached && <span className="note-success">from cache</span>}
        {job.rerunOf && <span className="hint">re-run</span>}
        <span className="section-index ml-auto">
          {formatDateTime(job.createdAt)}
          {duration && ` · ${duration}`}
        </span>
      </div>
      {step && !isTerminal(job) && <p className="muted">{step}</p>}
      {job.status === 'FAILED' && job.errorMessage && <p className="alert">{job.errorMessage}</p>}
      {job.status === 'COMPLETED' && job.outputFiles.length > 0 && (
        <ul className="stack">
          {job.outputFiles.map((file) => (
            <DownloadButton key={file.id} file={file} />
          ))}
        </ul>
      )}
      {job.status === 'COMPLETED' && job.outputFiles.length === 0 && (
        <p className="hint">The output files have expired.</p>
      )}
      {job.canRerun && !askSecrets && (
        <button
          type="button"
          onClick={startRerun}
          disabled={rerun.isPending}
          className="pill-btn-secondary pill-btn--sm"
        >
          {rerun.isPending ? 'Re-running…' : 'Re-run'}
        </button>
      )}
      {askSecrets && (
        <RerunForm
          jobId={job.id}
          secrets={job.secretOptions}
          busy={rerun.isPending}
          onCancel={() => setAskSecrets(false)}
          onSubmit={(secrets) =>
            rerun.mutate({ id: job.id, secrets }, { onSuccess: () => setAskSecrets(false) })
          }
        />
      )}
      {rerun.error && <p className="alert">{errorText(rerun.error)}</p>}
    </li>
  );
}
