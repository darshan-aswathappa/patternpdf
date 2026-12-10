import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { TOOLS } from '../test/fixtures';
import { OrganizePage } from './OrganizePage';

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

const queuedJob = {
  id: 'job-9',
  type: 'organize',
  status: 'QUEUED',
  progress: 0,
  currentStep: null,
  totalSteps: null,
  stepType: null,
  outputFiles: [],
  errorMessage: null,
  createdAt: '2026-01-01T00:00:00Z',
  startedAt: null,
  finishedAt: null,
};

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <OrganizePage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function uploadPdf(pages: number | null) {
  vi.mocked(fetch).mockImplementation(async (url, init) => routes(String(url), init, pages));
  await userEvent.upload(
    await screen.findByLabelText(/Upload PDF files/),
    new File(['%PDF-1'], 'doc.pdf', { type: 'application/pdf' }),
  );
}

function routes(url: string, init: RequestInit | undefined, pages: number | null) {
  if (url === '/api/tools') return Promise.resolve(json(TOOLS));
  if (url === '/api/files' && init?.method === 'POST') {
    return Promise.resolve(
      json([
        {
          id: 'f1',
          originalName: 'doc.pdf',
          contentType: 'application/pdf',
          sizeBytes: 10,
          pageCount: pages,
        },
      ]),
    );
  }
  if (url === '/api/jobs') return Promise.resolve(json(queuedJob, 202));
  return Promise.resolve(json({}, 404));
}

const order = () =>
  screen
    .getAllByRole('listitem')
    .map((li) => li.getAttribute('aria-label') ?? '')
    .filter((label) => label.startsWith('Position'))
    .map((label) => label.match(/page (\d+)/)?.[1]);

describe('OrganizePage', () => {
  beforeEach(() => {
    vi.stubGlobal('EventSource', SilentEventSource);
    vi.stubGlobal(
      'fetch',
      vi.fn(async (url: string, init?: RequestInit) => routes(url, init, 3)),
    );
  });

  afterEach(() => vi.unstubAllGlobals());

  it('edits pages, undoes and redoes, and applies the plan', async () => {
    renderPage();
    await uploadPdf(3);
    await screen.findByText('3 of 3 pages kept');
    expect(screen.getByRole('button', { name: 'Apply' })).toBeDisabled();

    await userEvent.click(screen.getByRole('button', { name: 'Move page 1 later' }));
    await userEvent.click(screen.getByRole('button', { name: 'Rotate page 3 right' }));
    await userEvent.click(screen.getByRole('button', { name: 'Delete page 2' }));
    expect(order()).toEqual(['1', '3']);
    expect(screen.getByText(/2 of 3 pages kept · 1 deleted/)).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Undo' }));
    expect(order()).toEqual(['2', '1', '3']);
    await userEvent.click(screen.getByRole('button', { name: 'Redo' }));
    expect(order()).toEqual(['1', '3']);

    await userEvent.click(screen.getByRole('button', { name: 'Apply' }));
    await waitFor(() => expect(fetch).toHaveBeenCalledWith('/api/jobs', expect.anything()));
    const call = vi.mocked(fetch).mock.calls.find(([url]) => url === '/api/jobs');
    expect(JSON.parse(call?.[1]?.body as string)).toEqual({
      type: 'organize',
      inputFileIds: ['f1'],
      options: { plan: '1,3:90' },
    });
    expect(await screen.findByText('Queued')).toBeInTheDocument();
  });

  it('undoes with the keyboard and resets everything', async () => {
    renderPage();
    await uploadPdf(2);
    await screen.findByText('2 of 2 pages kept');
    await userEvent.click(screen.getByRole('button', { name: 'Delete page 1' }));
    expect(order()).toEqual(['2']);
    await userEvent.keyboard('{Control>}z{/Control}');
    expect(order()).toEqual(['1', '2']);
    await userEvent.click(screen.getByRole('button', { name: 'Rotate page 1 left' }));
    await userEvent.click(screen.getByRole('button', { name: 'Reset all' }));
    expect(screen.getByRole('button', { name: 'Apply' })).toBeDisabled();
  });

  it('will not apply when every page is deleted', async () => {
    renderPage();
    await uploadPdf(1);
    await screen.findByText('1 of 1 page kept');
    await userEvent.click(screen.getByRole('button', { name: 'Delete page 1' }));
    expect(screen.getByText(/All pages are deleted/)).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Apply' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Every page is deleted');
  });

  it('explains when the page count is unknown', async () => {
    renderPage();
    await uploadPdf(null);
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not read the page count');
  });
});
