import { useLayoutEffect, useRef, useState } from 'react';
import { KIND_LABEL, patternsOfKind, type PatternKind } from '../../lib/patternCatalog';

const KINDS: PatternKind[] = ['creational', 'structural', 'behavioral'];

interface PatternBoardProps {
  /** Steps shown so far, per pattern. */
  counts: Record<string, number>;
  /** The pattern of the step on screen right now. */
  current: string | null;
  selected: string;
  /** Patterns the chosen run is expected to light up. */
  expected: ReadonlySet<string>;
  onSelect: (id: string) => void;
}

interface Spot {
  x: number;
  y: number;
  width: number;
  height: number;
}

/** All 15 patterns, grouped by textbook kind. A highlight glides to each one as the replay reaches it. */
export function PatternBoard({ counts, current, selected, expected, onSelect }: PatternBoardProps) {
  const board = useRef<HTMLDivElement>(null);
  const stations = useRef(new Map<string, HTMLButtonElement>());
  const [spot, setSpot] = useState<Spot | null>(null);

  useLayoutEffect(() => {
    const place = () => {
      const target = current ? stations.current.get(current) : undefined;
      const frame = board.current;
      if (!target || !frame) {
        setSpot(null);
        return;
      }
      const a = frame.getBoundingClientRect();
      const b = target.getBoundingClientRect();
      setSpot({ x: b.left - a.left, y: b.top - a.top, width: b.width, height: b.height });
    };
    place();
    window.addEventListener('resize', place);
    return () => window.removeEventListener('resize', place);
  }, [current]);

  return (
    <div className="board" ref={board}>
      <div
        className={`board-spotlight${spot ? ' is-on' : ''}`}
        aria-hidden="true"
        style={
          spot
            ? {
                width: spot.width,
                height: spot.height,
                transform: `translate(${spot.x}px, ${spot.y}px)`,
              }
            : undefined
        }
      />
      {KINDS.map((kind) => (
        <div key={kind} className="board-col">
          <h3 className="board-kind">{KIND_LABEL[kind]}</h3>
          <ul className="board-list">
            {patternsOfKind(kind).map((pattern) => {
              const count = counts[pattern.id] ?? 0;
              const classes = [
                'station',
                `station--${kind}`,
                count > 0 ? 'is-visited' : '',
                current === pattern.id ? 'is-current' : '',
                selected === pattern.id ? 'is-selected' : '',
                expected.has(pattern.id) ? 'is-expected' : '',
              ]
                .filter(Boolean)
                .join(' ');
              return (
                <li key={pattern.id}>
                  <button
                    type="button"
                    ref={(node) => {
                      if (node) stations.current.set(pattern.id, node);
                      else stations.current.delete(pattern.id);
                    }}
                    className={classes}
                    aria-pressed={selected === pattern.id}
                    aria-label={`${pattern.name}${count > 0 ? `, ${count} step${count === 1 ? '' : 's'} so far` : ''}`}
                    onClick={() => onSelect(pattern.id)}
                  >
                    <span className="station-name">{pattern.name}</span>
                    {count > 0 && (
                      <span key={count} className="station-count">
                        {count}
                      </span>
                    )}
                  </button>
                </li>
              );
            })}
          </ul>
        </div>
      ))}
    </div>
  );
}
