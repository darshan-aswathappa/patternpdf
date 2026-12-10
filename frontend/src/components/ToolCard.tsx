import { Link } from 'react-router-dom';
import type { ToolDescriptor } from '../api/types';
import { toolTint } from '../lib/toolTint';
import { ArrowIcon, ToolIcon } from './ToolIcon';

const INPUT_LABEL: Record<ToolDescriptor['inputKind'], string> = {
  PDF: 'PDF input',
  IMAGE: 'Image input',
  PROTECTED_PDF: 'Protected PDF input',
};

export function ToolCard({ tool }: { tool: ToolDescriptor }) {
  return (
    <Link to={`/tools/${tool.type}`} className={`tool-card tool-card--${toolTint(tool.type)}`}>
      <div className="tool-card-top">
        <ToolIcon type={tool.type} />
        <span className="arrow-circle" aria-hidden="true">
          <ArrowIcon />
        </span>
      </div>
      <div className="tool-body">
        <h2 className="tool-name">{tool.name}</h2>
        <p className="tool-desc">{tool.description}</p>
      </div>
      <div className="tool-meta">
        {INPUT_LABEL[tool.inputKind]}
        {tool.maxInputs > 1 ? ' · multiple files' : ''}
      </div>
    </Link>
  );
}
