import { Link, NavLink, Route, Routes } from 'react-router-dom';
import { ErrorBoundary } from './components/ErrorBoundary';
import { HistoryPage } from './pages/HistoryPage';
import { HomePage } from './pages/HomePage';
import { OrganizePage } from './pages/OrganizePage';
import { PatternsPage } from './pages/PatternsPage';
import { PipelinePage } from './pages/PipelinePage';
import { ToolPage } from './pages/ToolPage';

const navClass = ({ isActive }: { isActive: boolean }) => `nav-link${isActive ? ' is-active' : ''}`;

export function App() {
  return (
    <div className="min-h-screen">
      <header className="app-header">
        <div className="header-inner">
          <div className="header-left">
            <Link to="/" className="wordmark" aria-label="PatternPDF home">
              PatternPDF
            </Link>
            <nav className="app-nav" aria-label="Main">
              <NavLink to="/" end className={navClass}>
                Tools
              </NavLink>
              <NavLink to="/pipeline" className={navClass}>
                Pipeline
              </NavLink>
              <NavLink to="/history" className={navClass}>
                History
              </NavLink>
              <NavLink to="/patterns" className={navClass}>
                Patterns
              </NavLink>
            </nav>
          </div>
        </div>
      </header>
      <main className="workspace">
        <ErrorBoundary>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/tools/organize" element={<OrganizePage />} />
            <Route path="/tools/:type" element={<ToolPage />} />
            <Route path="/pipeline" element={<PipelinePage />} />
            <Route path="/history" element={<HistoryPage />} />
            <Route path="/patterns" element={<PatternsPage />} />
            <Route
              path="*"
              element={
                <p className="muted">
                  Page not found.{' '}
                  <Link to="/" className="inline-link">
                    Back to all tools
                  </Link>
                </p>
              }
            />
          </Routes>
        </ErrorBoundary>
      </main>
    </div>
  );
}
