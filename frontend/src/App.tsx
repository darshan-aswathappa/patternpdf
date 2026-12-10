import { Link, NavLink, Route, Routes } from 'react-router-dom';
import { HistoryPage } from './pages/HistoryPage';
import { HomePage } from './pages/HomePage';
import { PipelinePage } from './pages/PipelinePage';
import { ToolPage } from './pages/ToolPage';

const navClass = ({ isActive }: { isActive: boolean }) =>
  `text-sm ${isActive ? 'font-medium text-indigo-700' : 'text-slate-600 hover:text-slate-900'}`;

export function App() {
  return (
    <div className="min-h-screen text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-5xl items-center px-4 py-3">
          <Link to="/" className="text-lg font-semibold tracking-tight">
            Pattern<span className="text-indigo-600">PDF</span>
          </Link>
          <nav className="ml-8 flex gap-5" aria-label="Main">
            <NavLink to="/" end className={navClass}>
              Tools
            </NavLink>
            <NavLink to="/pipeline" className={navClass}>
              Pipeline
            </NavLink>
            <NavLink to="/history" className={navClass}>
              History
            </NavLink>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-5xl px-4 py-8">
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/tools/:type" element={<ToolPage />} />
          <Route path="/pipeline" element={<PipelinePage />} />
          <Route path="/history" element={<HistoryPage />} />
          <Route path="*" element={<p className="text-sm text-slate-600">Page not found.</p>} />
        </Routes>
      </main>
    </div>
  );
}
