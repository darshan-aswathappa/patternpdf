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

const STATUS_STYLE: Record<JobDto['status'], string> = {
  QUEUED: 'bg-slate-100 text-slate-700',
  PROCESSING: 'bg-indigo-100 text-indigo-700',
  COMPLETED: 'bg-emerald-100 text-emerald-700',
  FAILED: 'bg-rose-100 text-rose-700',
  CANCELLED: 'bg-slate-100 text-slate-500',
};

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
    <li className="space-y-3 rounded-lg border border-slate-200 bg-white p-4">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
        <span className="text-sm font-medium text-slate-900">{jobTitle(job, toolNames)}</span>
        <span className={`rounded px-2 py-0.5 text-xs font-medium ${STATUS_STYLE[job.status]}`}>
          {job.status.toLowerCase()}
          {!isTerminal(job) && ` · ${job.progress}%`}
        </span>
        {job.cached && <span className="text-xs text-emerald-700">from cache</span>}
        {job.rerunOf && <span className="text-xs text-slate-500">re-run</span>}
        <span className="ml-auto text-xs text-slate-500">
          {formatDateTime(job.createdAt)}
          {duration && ` · ${duration}`}
        </span>
      </div>
      {step && !isTerminal(job) && <p className="text-xs text-slate-600">{step}</p>}
      {job.status === 'FAILED' && job.errorMessage && (
        <p className="text-xs text-rose-700">{job.errorMessage}</p>
      )}
      {job.status === 'COMPLETED' && job.outputFiles.length > 0 && (
        <ul className="space-y-2">
          {job.outputFiles.map((file) => (
            <DownloadButton key={file.id} file={file} />
          ))}
        </ul>
      )}
      {job.status === 'COMPLETED' && job.outputFiles.length === 0 && (
        <p className="text-xs text-slate-500">The output files have expired.</p>
      )}
      {job.canRerun && !askSecrets && (
        <button
          type="button"
          onClick={startRerun}
          disabled={rerun.isPending}
          className="rounded-md border border-slate-300 px-3 py-1.5 text-xs text-slate-700 hover:bg-slate-50 disabled:opacity-60"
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
      {rerun.error && <p className="text-xs text-rose-700">{errorText(rerun.error)}</p>}
    </li>
  );
}
