import { act, renderHook, waitFor } from '@testing-library/react';
import type { TraceStep } from '../api/types';
import { CLIENT_ID_KEY } from '../lib/clientId';
import { jobFixture } from '../test/fixtures';
import { usePatternTrace } from './usePatternTrace';

type Listener = (event: MessageEvent<string>) => void;

class FakeEventSource {
  static readonly CLOSED = 2;
  static instances: FakeEventSource[] = [];
  readyState = 1;
  onerror: (() => void) | null = null;
  private listeners = new Map<string, Listener[]>();

  constructor(readonly url: string) {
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
}

const step = (seq: number, pattern: string): TraceStep => ({
  seq,
  pattern,
  role: 'role',
  site: 'Site.method',
  detail: `step ${seq}`,
  thread: 'main',
  atMillis: seq,
});

const json = (body: unknown) =>
  new Response(JSON.stringify(body), {
    status: 200,
    headers: { 'Content-Type': 'application/json' },
  });

describe('usePatternTrace', () => {
  let recorded: TraceStep[];

  beforeEach(() => {
    window.localStorage.setItem(CLIENT_ID_KEY, 'client-9');
    FakeEventSource.instances = [];
    recorded = [step(1, 'facade'), step(2, 'factory')];
    vi.stubGlobal('EventSource', FakeEventSource);
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => json(recorded)),
    );
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    window.localStorage.clear();
  });

  it('does nothing without a job', () => {
    const { result } = renderHook(() => usePatternTrace(null));
    expect(result.current).toEqual({ steps: [], finished: false });
    expect(FakeEventSource.instances).toHaveLength(0);
  });

  it('replays the steps recorded before the stream opened, then adds live ones without repeats', async () => {
    const { result } = renderHook(() => usePatternTrace('job-1'));
    const source = FakeEventSource.instances[0];
    expect(source.url).toContain('/api/jobs/job-1/events');

    act(() => source.emit('snapshot', jobFixture({ status: 'PROCESSING' })));
    await waitFor(() => expect(result.current.steps.map((s) => s.seq)).toEqual([1, 2]));

    act(() => {
      source.emit('trace', step(3, 'state'));
      source.emit('trace', step(2, 'factory'));
    });
    expect(result.current.steps.map((s) => s.seq)).toEqual([1, 2, 3]);
    expect(result.current.finished).toBe(false);
  });

  it('is finished once the job ends and the final trace has been fetched', async () => {
    const { result } = renderHook(() => usePatternTrace('job-1'));
    const source = FakeEventSource.instances[0];
    recorded = [step(1, 'facade'), step(2, 'factory'), step(3, 'observer')];
    act(() => source.emit('completed', { jobId: 'job-1' }));
    await waitFor(() => expect(result.current.finished).toBe(true));
    expect(result.current.steps).toHaveLength(3);
    expect(source.readyState).toBe(FakeEventSource.CLOSED);
  });

  it('closes the stream when the page leaves', () => {
    const { unmount } = renderHook(() => usePatternTrace('job-1'));
    const source = FakeEventSource.instances[0];
    unmount();
    expect(source.readyState).toBe(FakeEventSource.CLOSED);
  });

  it('starts again from nothing for a different job', async () => {
    const { result, rerender } = renderHook(({ id }) => usePatternTrace(id), {
      initialProps: { id: 'job-1' as string | null },
    });
    act(() => FakeEventSource.instances[0].emit('trace', step(1, 'facade')));
    expect(result.current.steps).toHaveLength(1);
    rerender({ id: null });
    expect(result.current).toEqual({ steps: [], finished: false });
  });
});
