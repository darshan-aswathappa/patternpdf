import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { TOOLS } from '../test/fixtures';
import { PipelinePage } from './PipelinePage';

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
  id: 'job-7',
  type: 'pipeline',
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
        <PipelinePage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function addStep(name: string) {
  await userEvent.selectOptions(screen.getByLabelText('Add a step'), name);
  await userEvent.click(screen.getByRole('button', { name: 'Add step' }));
}

describe('PipelinePage', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    vi.stubGlobal('EventSource', SilentEventSource);
    fetchMock = vi.fn(async (url: string, init?: RequestInit) => {
      if (url === '/api/tools') return json(TOOLS);
      if (url === '/api/files' && init?.method === 'POST') {
        return json([
          {
            id: 'f1',
            originalName: 'a.pdf',
            contentType: 'application/pdf',
            sizeBytes: 10,
            pageCount: 1,
          },
          {
            id: 'f2',
            originalName: 'b.pdf',
            contentType: 'application/pdf',
            sizeBytes: 10,
            pageCount: 2,
          },
        ]);
      }
      if (url === '/api/pipelines') return json(queuedJob, 202);
      return json({}, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => vi.unstubAllGlobals());

  it('builds steps, flags an incompatible chain and submits a valid one', async () => {
    renderPage();
    await screen.findByRole('option', { name: 'Merge PDFs' });

    await addStep('Merge PDFs');
    await addStep('Extract Text');
    await addStep('Compress PDF');
    const list = screen.getByRole('list', { name: 'Pipeline steps' });
    expect(
      within(list)
        .getAllByRole('listitem')
        .map((li) => li.getAttribute('aria-label')),
    ).toEqual(['Step 1: Merge PDFs', 'Step 2: Extract Text', 'Step 3: Compress PDF']);

    await userEvent.click(screen.getByRole('button', { name: 'Run pipeline' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Step 1 (Merge PDFs) needs 2–50 file(s)');

    const input = screen.getByLabelText(/Upload PDF files/);
    await userEvent.upload(input, [
      new File(['%PDF-1'], 'a.pdf', { type: 'application/pdf' }),
      new File(['%PDF-2'], 'b.pdf', { type: 'application/pdf' }),
    ]);
    await screen.findByText('b.pdf');
    await waitFor(() =>
      expect(screen.getByRole('alert')).toHaveTextContent(
        'Step 3 (Compress PDF) cannot follow Extract Text',
      ),
    );

    await userEvent.click(screen.getByRole('button', { name: 'Remove step 3' }));
    await userEvent.click(screen.getByRole('button', { name: 'Run pipeline' }));

    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith('/api/pipelines', expect.anything()),
    );
    const call = fetchMock.mock.calls.find(([url]) => url === '/api/pipelines');
    expect(JSON.parse(call?.[1]?.body as string)).toEqual({
      inputFileIds: ['f1', 'f2'],
      steps: [
        { type: 'merge', options: {} },
        { type: 'extract-text', options: {} },
      ],
    });
    expect(await screen.findByText('Queued')).toBeInTheDocument();
  });

  it('gives each step its own option fields', async () => {
    renderPage();
    await screen.findByRole('option', { name: 'Add Watermark' });
    await addStep('Add Watermark');
    await addStep('Add Watermark');
    const fields = screen.getAllByLabelText(/Watermark text/);
    expect(fields).toHaveLength(2);
    expect(fields[0].id).not.toBe(fields[1].id);
    await userEvent.type(fields[0], 'ONE');
    expect(fields[0]).toHaveValue('ONE');
    expect(fields[1]).toHaveValue('');
  });
});
