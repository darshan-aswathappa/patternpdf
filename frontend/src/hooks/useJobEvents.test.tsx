import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, renderHook, waitFor } from '@testing-library/react';
import type { ReactNode } from 'react';
import type { JobDto } from '../api/types';
import { CLIENT_ID_KEY } from '../lib/clientId';
import { useJobEvents } from './useJobEvents';

type Listener = (event: MessageEvent<string>) => void;

/** Minimal stand-in for the browser EventSource, driven by the test. */
class FakeEventSource {
  static readonly CONNECTING = 0;
  static readonly OPEN = 1;
  static readonly CLOSED = 2;
  static instances: FakeEventSource[] = [];

  readonly url: string;
  readyState = FakeEventSource.OPEN;
  onerror: (() => void) | null = null;
  private listeners = new Map<string, Listener[]>();

  constructor(url: string) {
    this.url = url;
    FakeEventSource.instances.push(this);
  }

  addEventListener(name: string, listener: Listener) {
    this.listeners.set(name, [...(this.listeners.get(name) ?? []), listener]);
  }

  close() {
    this.readyState = FakeEventSource.CLOSED;
  }

  emit(name: string, data: unknown) {
    const event = new MessageEvent(name, { data: JSON.stringify(data) });
    (this.listeners.get(name) ?? []).forEach((listener) => listener(event));
  }

  fail() {
    this.readyState = FakeEventSource.CLOSED;
    this.onerror?.();
  }
}

const baseJob: JobDto = {
  id: 'job-1',
  type: 'pipeline',
  status: 'QUEUED',
  progress: 0,
  currentStep: null,
  totalSteps: null,
  stepType: null,
  outputFiles: [],
  errorMessage: null,
  cached: false,
  createdAt: '2026-01-01T00:00:00Z',
  startedAt: null,
  finishedAt: null,
};

function setup() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const wrapper = ({ children }: { children: ReactNode }) => (
    <QueryClientProvider client={client}>{children}</QueryClientProvider>
  );
  return renderHook(({ id }: { id: string | null }) => useJobEvents(id), {
    wrapper,
    initialProps: { id: 'job-1' as string | null },
  });
}

describe('useJobEvents', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    window.localStorage.setItem(CLIENT_ID_KEY, 'client-9');
    FakeEventSource.instances = [];
    vi.stubGlobal('EventSource', FakeEventSource);
    fetchMock = vi.fn(
      async () =>
        new Response(JSON.stringify({ ...baseJob, status: 'COMPLETED', progress: 100 }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
    );
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => vi.unstubAllGlobals());

  it('subscribes with the client id and applies snapshot and progress events', async () => {
    const { result } = setup();
    const source = FakeEventSource.instances[0];
    expect(source.url).toBe('/api/jobs/job-1/events?clientId=client-9');

    act(() => source.emit('snapshot', baseJob));
    await waitFor(() => expect(result.current.data?.status).toBe('QUEUED'));

    act(() =>
      source.emit('progress', {
        jobId: 'job-1',
        percent: 40,
        step: 2,
        totalSteps: 4,
        stepType: 'watermark',
      }),
    );
    await waitFor(() => expect(result.current.data?.progress).toBe(40));
    expect(result.current.data).toMatchObject({
      status: 'PROCESSING',
      currentStep: 2,
      totalSteps: 4,
      stepType: 'watermark',
    });
  });

  it('closes the stream and fetches the final job when it completes', async () => {
    const { result } = setup();
    const source = FakeEventSource.instances[0];
    act(() => source.emit('snapshot', baseJob));
    fetchMock.mockClear();

    act(() => source.emit('completed', { jobId: 'job-1', outputFileIds: [] }));

    expect(source.readyState).toBe(FakeEventSource.CLOSED);
    await waitFor(() => expect(result.current.data?.status).toBe('COMPLETED'));
    expect(fetchMock).toHaveBeenCalled();
  });

  it('closes at once when the snapshot is already terminal, so EventSource does not reconnect', () => {
    setup();
    const source = FakeEventSource.instances[0];
    act(() => source.emit('snapshot', { ...baseJob, status: 'FAILED' }));
    expect(source.readyState).toBe(FakeEventSource.CLOSED);
  });

  it('closes the stream when the component unmounts', () => {
    const { unmount } = setup();
    const source = FakeEventSource.instances[0];
    unmount();
    expect(source.readyState).toBe(FakeEventSource.CLOSED);
  });

  it('opens nothing without a job id', () => {
    const { rerender } = setup();
    FakeEventSource.instances = [];
    rerender({ id: null });
    expect(FakeEventSource.instances).toHaveLength(0);
  });

  it('falls back to polling when the stream fails for good', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    try {
      fetchMock.mockImplementation(
        async () =>
          new Response(JSON.stringify({ ...baseJob, status: 'PROCESSING', progress: 10 }), {
            status: 200,
            headers: { 'Content-Type': 'application/json' },
          }),
      );
      setup();
      expect(fetchMock).not.toHaveBeenCalled();
      act(() => FakeEventSource.instances[0].fail());
      await act(async () => {
        await vi.advanceTimersByTimeAsync(2500);
      });
      expect(fetchMock.mock.calls.length).toBeGreaterThanOrEqual(2);
    } finally {
      vi.useRealTimers();
    }
  });
});
