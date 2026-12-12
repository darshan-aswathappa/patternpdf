import { act, renderHook } from '@testing-library/react';
import { useTracePlayback } from './useTracePlayback';

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

/** Advances in small acts so each step's re-render can schedule the next step's timer, as in a browser. */
const tick = (ms: number) => {
  for (let elapsed = 0; elapsed < ms; elapsed += 50) act(() => void vi.advanceTimersByTime(50));
};

describe('useTracePlayback', () => {
  it('reveals one step at a time, on its own', () => {
    const { result } = renderHook(() => useTracePlayback(3));
    expect(result.current.shown).toBe(0);
    tick(700);
    expect(result.current.shown).toBe(1);
    tick(1400);
    expect(result.current.shown).toBe(3);
    expect(result.current.atEnd).toBe(true);
  });

  it('waits for steps that have not arrived yet, then carries on when they do', () => {
    const { result, rerender } = renderHook(({ total }) => useTracePlayback(total), {
      initialProps: { total: 1 },
    });
    tick(5000);
    expect(result.current.shown).toBe(1);
    rerender({ total: 3 });
    tick(1400);
    expect(result.current.shown).toBe(3);
  });

  it('pauses, and stepping by hand pauses too', () => {
    const { result } = renderHook(() => useTracePlayback(5));
    act(() => result.current.pause());
    tick(5000);
    expect(result.current.shown).toBe(0);
    act(() => result.current.stepForward());
    act(() => result.current.stepForward());
    expect(result.current.shown).toBe(2);
    act(() => result.current.stepBack());
    expect(result.current.shown).toBe(1);
    expect(result.current.playing).toBe(false);
  });

  it('never steps below the start or past what has arrived', () => {
    const { result } = renderHook(() => useTracePlayback(2));
    act(() => result.current.stepBack());
    expect(result.current.shown).toBe(0);
    act(() => result.current.jumpTo(99));
    expect(result.current.shown).toBe(2);
  });

  it('plays faster at 2x and slower at 0.5x', () => {
    const { result } = renderHook(() => useTracePlayback(4));
    act(() => result.current.setSpeed(2));
    tick(350);
    expect(result.current.shown).toBe(1);
    act(() => result.current.setSpeed(0.5));
    tick(1000);
    expect(result.current.shown).toBe(1);
    tick(400);
    expect(result.current.shown).toBe(2);
  });

  it('plays again from the start when asked after the end', () => {
    const { result } = renderHook(() => useTracePlayback(2));
    tick(1400);
    expect(result.current.atEnd).toBe(true);
    act(() => result.current.play());
    expect(result.current.shown).toBe(0);
    expect(result.current.playing).toBe(true);
  });

  it('restart goes back to step zero and plays', () => {
    const { result } = renderHook(() => useTracePlayback(3));
    tick(1400);
    act(() => result.current.restart());
    expect(result.current.shown).toBe(0);
    expect(result.current.playing).toBe(true);
  });
});
