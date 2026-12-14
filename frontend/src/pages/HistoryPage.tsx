import { useHistory, useTools } from '../api/queries';
import { ErrorMessage } from '../components/ErrorMessage';
import { Loading } from '../components/Loading';
import { HistoryRow } from '../components/HistoryRow';
import { errorText } from '../lib/errors';
import { toolNames } from '../lib/pipeline';

/** Past jobs for this browser (its client id), newest first, with downloads and re-run. */
export function HistoryPage() {
  const { data: jobs, isPending, error, refetch } = useHistory();
  const { data: tools } = useTools();
  const names = toolNames(tools);

  return (
    <div className="workspace--narrow">
      <div className="page-head">
        <div>
          <h1 className="page-title">History</h1>
          <p className="page-intro">
            Jobs from this browser, newest first. Output files are kept for 24 hours.
          </p>
        </div>
      </div>
      {isPending && <Loading what="history" />}
      {error && (
        <div className="space-y-3">
          <ErrorMessage message={`Could not load history: ${errorText(error)}`} />
          <button type="button" onClick={() => refetch()} className="pill-btn-secondary">
            Try again
          </button>
        </div>
      )}
      {jobs && jobs.length === 0 && (
        <p className="muted">No jobs yet. Run a tool or a pipeline first.</p>
      )}
      {jobs && jobs.length > 0 && (
        <ul className="stack" aria-label="Past jobs">
          {jobs.map((job) => (
            <HistoryRow key={job.id} job={job} toolNames={names} />
          ))}
        </ul>
      )}
    </div>
  );
}
