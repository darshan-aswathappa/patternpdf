import { useEffect, useRef } from 'react';
import type { TraceStep } from '../../api/types';
import { findPattern } from '../../lib/patternCatalog';

/** How close to the bottom (in px) still counts as "following along". */
const FOLLOW_THRESHOLD_PX = 24;
/** How long a smooth scroll to the newest line is given before we trust the scroll position again. */
const GLIDE_MS = 500;
const REDUCED_MOTION = '(prefers-reduced-motion: reduce)';

interface TraceLogProps {
  /** Every step the replay has reached so far (jumping back does not remove the later ones). */
  steps: TraceStep[];
  /** The step the replay is on; defaults to the newest one. */
  currentSeq?: number | null;
  onSelect: (seq: number) => void;
}

/**
 * Transcript of the run, one line per step. It follows new lines while the viewer is at the bottom; scrolling
 * up stops it, and scrolling back to the bottom starts it again. Only this box scrolls, never the page.
 */
export function TraceLog({ steps, currentSeq, onSelect }: TraceLogProps) {
  const newest = steps.length > 0 ? steps[steps.length - 1].seq : null;
  const activeSeq = currentSeq === undefined ? newest : currentSeq;
  const listRef = useRef<HTMLOListElement>(null);
  const following = useRef(true);
  // true while our own smooth scroll is running, so it is not mistaken for the viewer scrolling up
  const gliding = useRef(false);
  const glideTimer = useRef<ReturnType<typeof setTimeout>>();

  const onScroll = () => {
    const list = listRef.current;
    if (!list || gliding.current) return;
    following.current =
      list.scrollHeight - list.scrollTop - list.clientHeight <= FOLLOW_THRESHOLD_PX;
  };

  // any hands-on scrolling by the viewer takes over from the glide
  const takeOver = () => {
    gliding.current = false;
  };

  useEffect(() => {
    const list = listRef.current;
    if (!list || !following.current) return;
    const calm = typeof matchMedia === 'function' && matchMedia(REDUCED_MOTION).matches;
    if (calm || typeof list.scrollTo !== 'function') {
      list.scrollTop = list.scrollHeight;
      return;
    }
    gliding.current = true;
    list.scrollTo({ top: list.scrollHeight, behavior: 'smooth' });
    clearTimeout(glideTimer.current);
    glideTimer.current = setTimeout(() => {
      gliding.current = false;
    }, GLIDE_MS);
  }, [steps.length]);

  // Stepping or jumping back to an earlier line brings that line into view. Moving along with new lines is left
  // to the follow logic above, so a viewer who has scrolled away is never pulled back.
  useEffect(() => {
    const list = listRef.current;
    if (!list || activeSeq === null || activeSeq === newest) return;
    const row = list.querySelector<HTMLElement>('.is-current');
    if (!row) return;
    const rowTop =
      row.getBoundingClientRect().top - list.getBoundingClientRect().top + list.scrollTop;
    const inView =
      rowTop >= list.scrollTop && rowTop + row.offsetHeight <= list.scrollTop + list.clientHeight;
    if (inView) return;
    const top = Math.max(0, rowTop - (list.clientHeight - row.offsetHeight) / 2);
    const calm = typeof matchMedia === 'function' && matchMedia(REDUCED_MOTION).matches;
    if (calm || typeof list.scrollTo !== 'function') {
      list.scrollTop = top;
      return;
    }
    gliding.current = true;
    list.scrollTo({ top, behavior: 'smooth' });
    clearTimeout(glideTimer.current);
    glideTimer.current = setTimeout(() => {
      gliding.current = false;
    }, GLIDE_MS);
  }, [activeSeq, newest]);

  useEffect(() => () => clearTimeout(glideTimer.current), []);

  if (steps.length === 0) {
    return <p className="hint">Nothing recorded yet.</p>;
  }
  return (
    <ol
      ref={listRef}
      onScroll={onScroll}
      onWheel={takeOver}
      onTouchStart={takeOver}
      onPointerDown={takeOver}
      onKeyDown={takeOver}
      className="trace-log"
      aria-label="What the server recorded"
    >
      {steps.map((step) => (
        <li
          key={step.seq}
          className={
            step.seq === activeSeq
              ? 'is-current'
              : activeSeq !== null && step.seq > activeSeq
                ? 'is-ahead'
                : undefined
          }
        >
          <button type="button" onClick={() => onSelect(step.seq)}>
            <span className="log-seq">{String(step.seq).padStart(2, '0')}</span>
            <span className="log-pattern">{findPattern(step.pattern)?.name ?? step.pattern}</span>
            <span className="log-site">{step.site}</span>
            <span className="log-detail">{step.detail}</span>
          </button>
        </li>
      ))}
    </ol>
  );
}
