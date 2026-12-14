import { Link, useParams } from 'react-router-dom';
import { useTools } from '../api/queries';
import { ErrorMessage } from '../components/ErrorMessage';
import { Loading } from '../components/Loading';
import { ToolIcon } from '../components/ToolIcon';
import { toolTint } from '../lib/toolTint';
import { errorText } from '../lib/errors';
import { ToolWorkspace } from './ToolWorkspace';

export function ToolPage() {
  const { type } = useParams<{ type: string }>();
  const { data: tools, isPending, error } = useTools();
  const tool = tools?.find((t) => t.type === type);

  return (
    <div className="workspace--narrow">
      <Link to="/" className="back-link">
        ← All tools
      </Link>
      {isPending && <Loading what="tool" />}
      {error && <ErrorMessage message={`Could not load tools: ${errorText(error)}`} />}
      {tools && !tool && <ErrorMessage message={`Unknown tool "${type}".`} />}
      {tool && (
        <>
          <div className="page-head">
            <div className="flex items-start gap-5">
              <span className={`tool-badge tool-badge--${toolTint(tool.type)}`}>
                <ToolIcon type={tool.type} />
              </span>
              <div>
                <h1 className="page-title">{tool.name}</h1>
                <p className="page-intro">{tool.description}</p>
              </div>
            </div>
          </div>
          <ToolWorkspace key={tool.type} tool={tool} />
        </>
      )}
    </div>
  );
}
