import { api } from '../api/client';
import { jobFixture } from '../test/fixtures';
import { startScenario } from './demoRun';
import { SCENARIOS, findScenario } from './patternScenarios';

vi.mock('../api/client', () => ({
  api: {
    uploadFiles: vi.fn(),
    submitJob: vi.fn(),
    submitPipeline: vi.fn(),
    rerunJob: vi.fn(),
    getJob: vi.fn(),
  },
}));

const mocked = vi.mocked(api);

describe('startScenario', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => new Response(new Blob(['%PDF-1.4']), { status: 200 })),
    );
    mocked.uploadFiles.mockImplementation(async (files) =>
      files.map((file, i) => ({
        id: `file-${i}`,
        originalName: file.name,
        contentType: 'application/pdf',
        sizeBytes: 8,
        pageCount: 1,
      })),
    );
  });

  afterEach(() => vi.unstubAllGlobals());

  it('uploads every sample of the scenario and submits one traced job', async () => {
    mocked.submitJob.mockResolvedValue(jobFixture({ id: 'job-merge' }));
    const job = await startScenario(findScenario('merge')!);
    const uploaded = mocked.uploadFiles.mock.calls[0][0];
    expect(uploaded.map((f) => f.name)).toEqual(['quarterly-report.pdf', 'appendix.pdf']);
    expect(mocked.submitJob).toHaveBeenCalledWith(
      { type: 'merge', inputFileIds: ['file-0', 'file-1'], options: {} },
      { trace: true },
    );
    expect(job.id).toBe('job-merge');
  });

  it('submits a traced pipeline with all of its steps', async () => {
    mocked.submitPipeline.mockResolvedValue(jobFixture({ id: 'job-pipe', type: 'pipeline' }));
    await startScenario(findScenario('pipeline')!);
    const [request, options] = mocked.submitPipeline.mock.calls[0];
    expect(request.steps.map((s) => s.type)).toEqual(['rotate', 'watermark', 'compress']);
    expect(options).toEqual({ trace: true });
  });

  it('for a re-run, finishes an untraced first job and traces only the re-run', async () => {
    mocked.submitJob.mockResolvedValue(jobFixture({ id: 'first', status: 'QUEUED' }));
    mocked.getJob.mockResolvedValue(jobFixture({ id: 'first', status: 'COMPLETED' }));
    mocked.rerunJob.mockResolvedValue(jobFixture({ id: 'second', rerunOf: 'first' }));
    const job = await startScenario(findScenario('rerun')!);
    expect(mocked.submitJob.mock.calls[0][1]).toEqual({ trace: false });
    expect(mocked.rerunJob).toHaveBeenCalledWith('first', {}, { trace: true });
    expect(job.id).toBe('second');
  });

  it('does not re-run a first job that failed, and says why', async () => {
    mocked.submitJob.mockResolvedValue(jobFixture({ id: 'first' }));
    mocked.getJob.mockResolvedValue(
      jobFixture({ id: 'first', status: 'FAILED', errorMessage: 'boom' }),
    );
    await expect(startScenario(findScenario('rerun')!)).rejects.toThrow('boom');
    expect(mocked.rerunJob).not.toHaveBeenCalled();
  });

  it('reports a missing sample file instead of uploading nothing', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => new Response('nope', { status: 404 })),
    );
    await expect(startScenario(SCENARIOS[0])).rejects.toThrow(/sample file/);
    expect(mocked.uploadFiles).not.toHaveBeenCalled();
  });
});
