import { Link } from 'react-router-dom';
import { useTools } from '../api/queries';
import { ErrorMessage } from '../components/ErrorMessage';
import { errorText } from '../lib/errors';
import { ToolCard } from '../components/ToolCard';

export function HomePage() {
  const { data: tools, isPending, error, refetch } = useTools();

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-900">PDF tools</h1>
        <p className="mt-1 text-sm text-slate-600">
          Pick a tool. Files are processed on the server and kept for 24 hours.
        </p>
        <p className="mt-2 text-sm text-slate-600">
          Need several in a row?{' '}
          <Link to="/pipeline" className="font-medium text-indigo-600 hover:underline">
            Build a pipeline
          </Link>
          .
        </p>
      </header>
      {isPending && <p className="text-sm text-slate-500">Loading tools…</p>}
      {error && (
        <div className="space-y-2">
          <ErrorMessage message={`Could not load tools: ${errorText(error)}`} />
          <button
            type="button"
            onClick={() => refetch()}
            className="text-sm text-indigo-600 hover:underline"
          >
            Try again
          </button>
        </div>
      )}
      {tools && tools.length === 0 && <p className="text-sm text-slate-500">No tools available.</p>}
      {tools && tools.length > 0 && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {tools.map((tool) => (
            <ToolCard key={tool.type} tool={tool} />
          ))}
        </div>
      )}
    </div>
  );
}
