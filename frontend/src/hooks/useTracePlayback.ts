import { useCallback, useEffect, useState } from 'react';

export const SPEEDS = [0.5, 1, 2, 4] as const;
export type Speed = (typeof SPEEDS)[number];
const BASE_STEP_MS = 700;

export interface TracePlayback {
  /** How many steps are on screen; the current one is shown[shown - 1]. */
  shown: number;
  playing: boolean;
  speed: Speed;
  atEnd: boolean;
  play: () => void;
  pause: () => void;
  stepForward: () => void;
  stepBack: () => void;
  restart: () => void;
  jumpTo: (count: number) => void;
  setSpeed: (speed: Speed) => void;
}

/**
 * Reveals a recorded trace one step at a time. The server finishes a job in milliseconds, so the page replays
 * what it recorded at a pace a person can follow; the viewer can pause, step, change speed or jump.
 *
 * @param total how many steps have arrived so far (it can keep growing while the replay is running)
 */
export function useTracePlayback(total: number): TracePlayback {
  const [shown, setShown] = useState(0);
  const [playing, setPlaying] = useState(true);
  const [speed, setSpeed] = useState<Speed>(1);

  const clamp = useCallback((n: number) => Math.max(0, Math.min(total, n)), [total]);

  useEffect(() => {
    if (!playing || shown >= total) return undefined;
    const timer = setTimeout(() => setShown((n) => n + 1), BASE_STEP_MS / speed);
    return () => clearTimeout(timer);
  }, [playing, shown, total, speed]);

  return {
    shown: clamp(shown),
    playing,
    speed,
    atEnd: total > 0 && shown >= total,
    play: () => {
      setPlaying(true);
      setShown((n) => (n >= total ? 0 : n));
    },
    pause: () => setPlaying(false),
    stepForward: () => {
      setPlaying(false);
      setShown((n) => clamp(n + 1));
    },
    stepBack: () => {
      setPlaying(false);
      setShown((n) => clamp(n - 1));
    },
    restart: () => {
      setShown(0);
      setPlaying(true);
    },
    jumpTo: (count) => {
      setPlaying(false);
      setShown(clamp(count));
    },
    setSpeed,
  };
}
