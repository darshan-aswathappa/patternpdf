import { Link, useParams } from 'react-router-dom';
import { useTools } from '../api/queries';
import { ErrorMessage } from '../components/ErrorMessage';
import { errorText } from '../lib/errors';
import { ToolWorkspace } from './ToolWorkspace';

export function ToolPage() {
  const { type } = useParams<{ type: string }>();
  const { data: tools, isPending, error } = useTools();
  const tool = tools?.find((t) => t.type === type);

  return (
    <div className="space-y-6">
      <Link to="/" className="text-sm text-indigo-600 hover:underline">
        ← All tools
      </Link>
      {isPending && <p className="text-sm text-slate-500">Loading…</p>}
      {error && <ErrorMessage message={`Could not load tools: ${errorText(error)}`} />}
      {tools && !tool && <ErrorMessage message={`Unknown tool "${type}".`} />}
      {tool && (
        <>
          <header>
            <h1 className="text-2xl font-semibold text-slate-900">{tool.name}</h1>
            <p className="mt-1 text-sm text-slate-600">{tool.description}</p>
          </header>
          <ToolWorkspace key={tool.type} tool={tool} />
        </>
      )}
    </div>
  );
}
