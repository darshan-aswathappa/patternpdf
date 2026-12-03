import { Link, Route, Routes } from 'react-router-dom';
import { HomePage } from './pages/HomePage';
import { ToolPage } from './pages/ToolPage';

export function App() {
  return (
    <div className="min-h-screen text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-5xl items-center px-4 py-3">
          <Link to="/" className="text-lg font-semibold tracking-tight">
            Pattern<span className="text-indigo-600">PDF</span>
          </Link>
        </div>
      </header>
      <main className="mx-auto max-w-5xl px-4 py-8">
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/tools/:type" element={<ToolPage />} />
          <Route path="*" element={<p className="text-sm text-slate-600">Page not found.</p>} />
        </Routes>
      </main>
    </div>
  );
}
