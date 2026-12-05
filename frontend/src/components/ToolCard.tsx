import { Link } from 'react-router-dom';
import type { ToolDescriptor } from '../api/types';

const INPUT_LABEL: Record<ToolDescriptor['inputKind'], string> = {
  PDF: 'PDF input',
  IMAGE: 'Image input',
  PROTECTED_PDF: 'Protected PDF input',
};

export function ToolCard({ tool }: { tool: ToolDescriptor }) {
  return (
    <Link
      to={`/tools/${tool.type}`}
      className="group block rounded-lg border border-slate-200 bg-white p-5 transition hover:border-indigo-400 hover:shadow-sm focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500"
    >
      <h2 className="text-base font-semibold text-slate-900 group-hover:text-indigo-700">
        {tool.name}
      </h2>
      <p className="mt-1 text-sm text-slate-600">{tool.description}</p>
      <p className="mt-3 text-xs uppercase tracking-wide text-slate-400">
        {INPUT_LABEL[tool.inputKind]}
        {tool.maxInputs > 1 ? ' · multiple files' : ''}
      </p>
    </Link>
  );
}
