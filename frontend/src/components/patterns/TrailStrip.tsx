import type { TrailStop } from '../../lib/trace';
import { findPattern } from '../../lib/patternCatalog';

interface TrailStripProps {
  trail: TrailStop[];
  /** seq of the step the replay is on; stops after it are shown dimmed but stay clickable. */
  currentSeq: number | null;
  onJump: (firstSeq: number) => void;
}

/** The route the request took through the patterns, in order, with repeats folded: Decorator ×3. */
export function TrailStrip({ trail, currentSeq, onJump }: TrailStripProps) {
  // the stop the replay is on is the last one that began at or before the current step
  let currentIndex = -1;
  trail.forEach((stop, index) => {
    if (currentSeq !== null && stop.firstSeq <= currentSeq) currentIndex = index;
  });
  if (trail.length === 0) {
    return (
      <div className="trail-wrap">
        <p className="hint">The route will appear here as the run is replayed.</p>
      </div>
    );
  }
  return (
    <div className="trail-wrap">
      <ol className="trail" aria-label="Route through the patterns">
        {trail.map((stop, index) => (
          <li key={`${stop.firstSeq}`} className="trail-item">
            <button
              type="button"
              className={`trail-stop${index === currentIndex ? ' is-current' : ''}${index > currentIndex ? ' is-ahead' : ''}`}
              aria-current={index === currentIndex ? 'step' : undefined}
              onClick={() => onJump(stop.firstSeq)}
            >
              {findPattern(stop.pattern)?.name ?? stop.pattern}
              {stop.count > 1 && (
                <span key={stop.count} className="trail-count">
                  {' '}
                  ×{stop.count}
                </span>
              )}
            </button>
          </li>
        ))}
      </ol>
    </div>
  );
}
