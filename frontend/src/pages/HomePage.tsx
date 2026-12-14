import { Link } from 'react-router-dom';
import { useTools } from '../api/queries';
import { ErrorMessage } from '../components/ErrorMessage';
import { ToolGridSkeleton } from '../components/Loading';
import { errorText } from '../lib/errors';
import { ToolCard } from '../components/ToolCard';

export function HomePage() {
  const { data: tools, isPending, error, refetch } = useTools();

  return (
    <div>
      <div className="page-head">
        <div>
          <h1 className="page-title">PDF tools</h1>
          <p className="page-intro">
            Pick a tool. Files are processed on the server and kept for 24 hours.{' '}
            <Link to="/pipeline" className="inline-link">
              Build a pipeline
            </Link>{' '}
            for running several tools in a row.
          </p>
        </div>
      </div>
      {isPending && <ToolGridSkeleton />}
      {error && (
        <div className="space-y-3">
          <ErrorMessage message={`Could not load tools: ${errorText(error)}`} />
          <button type="button" onClick={() => refetch()} className="pill-btn-secondary">
            Try again
          </button>
        </div>
      )}
      {tools && tools.length === 0 && <p className="muted">No tools available.</p>}
      {tools && tools.length > 0 && (
        <section className="tool-grid" aria-label="Available PDF tools">
          {tools.map((tool) => (
            <ToolCard key={tool.type} tool={tool} />
          ))}
        </section>
      )}
    </div>
  );
}
