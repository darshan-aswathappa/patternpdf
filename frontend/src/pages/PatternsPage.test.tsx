import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { CLIENT_ID_KEY } from '../lib/clientId';
import { jobFixture } from '../test/fixtures';
import { PatternsPage } from './PatternsPage';

class SilentEventSource {
  static readonly CLOSED = 2;
  readyState = 1;
  onerror: (() => void) | null = null;
  addEventListener() {}
  close() {
    this.readyState = 2;
  }
}

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

const trace = [
  {
    seq: 1,
    pattern: 'facade',
    role: 'Facade',
    site: 'PdfFacade.submitJob',
    detail: 'the controller makes one call',
    thread: 'http-1',
    atMillis: 1,
  },
  {
    seq: 2,
    pattern: 'factory',
    role: 'Creator',
    site: 'OperationFactory.create',
    detail: "'merge' picks MergeOperationProvider",
    thread: 'http-1',
    atMillis: 2,
  },
];

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <PatternsPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('PatternsPage', () => {
  let calls: { url: string; init?: RequestInit }[];

  beforeEach(() => {
    window.localStorage.setItem(CLIENT_ID_KEY, 'client-9');
    calls = [];
    vi.stubGlobal('EventSource', SilentEventSource);
    vi.stubGlobal(
      'fetch',
      vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
        const url = String(input);
        calls.push({ url, init });
        if (url.startsWith('/samples/'))
          return new Response(new Blob(['%PDF-1.4']), { status: 200 });
        if (url === '/api/files')
          return json([
            {
              id: 'f1',
              originalName: 'a.pdf',
              contentType: 'application/pdf',
              sizeBytes: 8,
              pageCount: 3,
            },
            {
              id: 'f2',
              originalName: 'b.pdf',
              contentType: 'application/pdf',
              sizeBytes: 8,
              pageCount: 2,
            },
          ]);
        if (url === '/api/jobs')
          return json(jobFixture({ id: 'job-77', type: 'merge', status: 'PROCESSING' }));
        if (url === '/api/jobs/job-77/trace') return json(trace);
        if (url === '/api/jobs/job-77') return json(jobFixture({ id: 'job-77', type: 'merge' }));
        return json({}, 404);
      }),
    );
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    window.localStorage.clear();
  });

  it('offers the four runs and all fifteen patterns before anything is run', () => {
    renderPage();
    expect(screen.getAllByRole('radio')).toHaveLength(4);
    expect(screen.getByRole('radio', { name: /Merge two PDFs/ })).toBeChecked();
    const board = screen
      .getByRole('button', { name: 'Singleton' })
      .closest('.board') as HTMLElement;
    expect(within(board).getAllByRole('button')).toHaveLength(15);
    expect(screen.queryByRole('group', { name: 'Replay controls' })).not.toBeInTheDocument();
  });

  it('keeps the whole route and transcript when the viewer jumps back to an earlier stop', async () => {
    renderPage();
    await userEvent.click(screen.getByRole('button', { name: 'Run it for real' }));
    await waitFor(() => expect(screen.getByText(/^1 \/ 2/)).toBeInTheDocument(), { timeout: 3000 });
    await userEvent.click(screen.getByRole('button', { name: 'Pause' }));
    await userEvent.click(screen.getByRole('button', { name: 'Next step' }));
    expect(screen.getByText(/^2 \/ 2/)).toBeInTheDocument();

    const route = screen.getByRole('list', { name: 'Route through the patterns' });
    await userEvent.click(within(route).getByRole('button', { name: /Facade/ }));

    // the replay is back on step 1, but nothing after it has been forgotten
    expect(screen.getByText(/^1 \/ 2/)).toBeInTheDocument();
    const later = within(route).getByRole('button', { name: /Factory Method/ });
    expect(later).toHaveClass('is-ahead');
    expect(within(route).getByRole('button', { name: /Facade/ })).toHaveAttribute(
      'aria-current',
      'step',
    );
    const log = screen.getByRole('list', { name: 'What the server recorded' });
    expect(within(log).getAllByRole('button')).toHaveLength(2);

    // and the viewer can walk forward again by clicking the dimmed stop
    await userEvent.click(later);
    expect(screen.getByText(/^2 \/ 2/)).toBeInTheDocument();
    expect(later).not.toHaveClass('is-ahead');
  });

  it('explains a pattern when it is clicked, including an honest note for a loose fit', async () => {
    renderPage();
    await userEvent.click(screen.getByRole('button', { name: 'Prototype' }));
    const detail = screen.getByRole('article', { name: 'Prototype pattern' });
    expect(within(detail).getByText(/takes a copy of the saved request/)).toBeInTheDocument();
    expect(within(detail).getByText('Good to know')).toBeInTheDocument();
    expect(within(detail).getByText(/Re-running a job from History/)).toBeInTheDocument();
  });

  it('shows no honest note for a pattern that is a direct fit', async () => {
    renderPage();
    await userEvent.click(screen.getByRole('button', { name: 'Observer' }));
    const detail = screen.getByRole('article', { name: 'Observer pattern' });
    expect(within(detail).queryByText('Good to know')).not.toBeInTheDocument();
  });

  it('runs the chosen scenario with tracing on and replays the recorded steps', async () => {
    renderPage();
    await userEvent.click(screen.getByRole('button', { name: 'Run it for real' }));

    await waitFor(() =>
      expect(screen.getByRole('group', { name: 'Replay controls' })).toBeInTheDocument(),
    );
    const submit = calls.find((c) => c.url === '/api/jobs' && c.init?.method === 'POST');
    expect(new Headers(submit?.init?.headers).get('X-Demo-Trace')).toBe('true');

    // pause, then step through by hand
    await waitFor(() => expect(screen.getByText(/^1 \/ 2/)).toBeInTheDocument(), { timeout: 3000 });
    await userEvent.click(screen.getByRole('button', { name: 'Pause' }));
    expect(screen.getByText('PdfFacade.submitJob', { selector: 'code' })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Next step' }));
    expect(screen.getByText('OperationFactory.create', { selector: 'code' })).toBeInTheDocument();
    const log = screen.getByRole('list', { name: 'What the server recorded' });
    expect(within(log).getAllByRole('listitem')).toHaveLength(2);
    expect(
      screen.getByRole('button', { name: /Factory Method, 1 step so far/ }),
    ).toBeInTheDocument();
  });

  it('says what went wrong when the run cannot start', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => new Response('missing', { status: 404 })),
    );
    renderPage();
    await userEvent.click(screen.getByRole('button', { name: 'Run it for real' }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/sample file/);
  });
});
