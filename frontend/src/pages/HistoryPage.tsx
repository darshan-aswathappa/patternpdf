import { useHistory, useTools } from '../api/queries';
import { ErrorMessage } from '../components/ErrorMessage';
import { HistoryRow } from '../components/HistoryRow';
import { errorText } from '../lib/errors';
import { toolNames } from '../lib/pipeline';

/** Past jobs for this browser (its client id), newest first, with downloads and re-run. */
export function HistoryPage() {
  const { data: jobs, isPending, error, refetch } = useHistory();
  const { data: tools } = useTools();
  const names = toolNames(tools);

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-900">History</h1>
        <p className="mt-1 text-sm text-slate-600">
          Jobs from this browser, newest first. Output files are kept for 24 hours.
        </p>
      </header>
      {isPending && <p className="text-sm text-slate-500">Loading history…</p>}
      {error && (
        <div className="space-y-2">
          <ErrorMessage message={`Could not load history: ${errorText(error)}`} />
          <button
            type="button"
            onClick={() => refetch()}
            className="text-sm text-indigo-600 hover:underline"
          >
            Try again
          </button>
        </div>
      )}
      {jobs && jobs.length === 0 && (
        <p className="text-sm text-slate-500">No jobs yet. Run a tool or a pipeline first.</p>
      )}
      {jobs && jobs.length > 0 && (
        <ul className="space-y-3" aria-label="Past jobs">
          {jobs.map((job) => (
            <HistoryRow key={job.id} job={job} toolNames={names} />
          ))}
        </ul>
      )}
    </div>
  );
}
