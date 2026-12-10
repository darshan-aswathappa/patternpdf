import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { TOOLS, jobFixture } from '../test/fixtures';
import { HistoryPage } from './HistoryPage';

class SilentEventSource {
  static readonly CLOSED = 2;
  static opened: string[] = [];
  readyState = 1;
  onerror: (() => void) | null = null;
  constructor(url: string) {
    SilentEventSource.opened.push(url);
  }
  addEventListener() {}
  close() {}
}

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

const pipelineJob = jobFixture({
  id: 'job-pipe',
  type: 'pipeline',
  options: { steps: [{ type: 'merge' }, { type: 'encrypt' }] },
  canRerun: true,
  cached: true,
  outputFiles: [
    {
      id: 'o1',
      originalName: 'a-merge-encrypt.pdf',
      contentType: 'application/pdf',
      sizeBytes: 900,
      pageCount: 3,
    },
  ],
  secretOptions: [
    { path: 'steps.1.userPassword', label: 'Step 2 (Encrypt PDF): Password', required: true },
  ],
});
const failedJob = jobFixture({
  id: 'job-fail',
  type: 'compress',
  status: 'FAILED',
  errorMessage: 'Could not read PDF',
  canRerun: true,
});
const runningJob = jobFixture({
  id: 'job-run',
  type: 'rotate',
  status: 'PROCESSING',
  progress: 40,
  finishedAt: null,
});

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <HistoryPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('HistoryPage', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    SilentEventSource.opened = [];
    vi.stubGlobal('EventSource', SilentEventSource);
    fetchMock = vi.fn(async (url: string) => {
      if (url === '/api/tools') return json(TOOLS);
      if (url.startsWith('/api/history')) return json([runningJob, pipelineJob, failedJob]);
      if (url.endsWith('/rerun')) return json(jobFixture({ id: 'job-new', status: 'QUEUED' }), 202);
      return json({}, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => vi.unstubAllGlobals());

  it('lists jobs newest first with titles, status, cache and downloads', async () => {
    renderPage();
    const list = await screen.findByRole('list', { name: 'Past jobs' });
    const rows = Array.from(list.children) as HTMLElement[];
    expect(rows).toHaveLength(3);
    expect(rows[0]).toHaveTextContent('processing · 40%');
    await waitFor(() => expect(rows[1]).toHaveTextContent('Merge PDFs → Encrypt PDF'));
    expect(rows[1]).toHaveTextContent('from cache');
    expect(
      within(rows[1]).getByRole('button', { name: /Download a-merge-encrypt.pdf/ }),
    ).toBeVisible();
    expect(rows[2]).toHaveTextContent('Could not read PDF');
    expect(SilentEventSource.opened).toEqual([expect.stringContaining('/api/jobs/job-run/events')]);
  });

  it('re-runs a job without passwords straight away', async () => {
    renderPage();
    await screen.findByText('Could not read PDF');
    const failedRow = screen.getByText('Could not read PDF').closest('li') as HTMLElement;
    await userEvent.click(within(failedRow).getByRole('button', { name: 'Re-run' }));
    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith('/api/jobs/job-fail/rerun', expect.anything()),
    );
    const call = fetchMock.mock.calls.find(([url]) => url === '/api/jobs/job-fail/rerun');
    expect(JSON.parse(call?.[1]?.body as string)).toEqual({ secrets: {} });
  });

  it('asks for the passwords again before re-running a protected pipeline', async () => {
    renderPage();
    const title = await screen.findByText('Merge PDFs → Encrypt PDF');
    const row = title.closest('li') as HTMLElement;
    await userEvent.click(within(row).getByRole('button', { name: 'Re-run' }));

    const confirm = within(row).getByRole('button', { name: 'Re-run now' });
    expect(confirm).toBeDisabled();
    await userEvent.type(within(row).getByLabelText(/Step 2 \(Encrypt PDF\): Password/), 'pw-2');
    await userEvent.click(confirm);

    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith('/api/jobs/job-pipe/rerun', expect.anything()),
    );
    const call = fetchMock.mock.calls.find(([url]) => url === '/api/jobs/job-pipe/rerun');
    expect(JSON.parse(call?.[1]?.body as string)).toEqual({
      secrets: { 'steps.1.userPassword': 'pw-2' },
    });
  });

  it('shows an empty state', async () => {
    fetchMock.mockImplementation(async (url: string) =>
      url === '/api/tools' ? json(TOOLS) : json([]),
    );
    renderPage();
    expect(await screen.findByText(/No jobs yet/)).toBeInTheDocument();
  });
});
