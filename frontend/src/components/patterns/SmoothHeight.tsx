import { useLayoutEffect, useRef, useState, type ReactNode } from 'react';

/**
 * Lets a box grow and shrink smoothly when its content changes size, instead of snapping. Without it the
 * explanation cards change height on every step and everything below them jumps.
 */
export function SmoothHeight({ children }: { children: ReactNode }) {
  const inner = useRef<HTMLDivElement>(null);
  const [height, setHeight] = useState<number | undefined>(undefined);

  useLayoutEffect(() => {
    const node = inner.current;
    if (!node) return undefined;
    const measure = () => setHeight(node.offsetHeight);
    measure();
    if (typeof ResizeObserver === 'undefined') return undefined;
    const observer = new ResizeObserver(measure);
    observer.observe(node);
    return () => observer.disconnect();
  }, []);

  return (
    <div className="smooth-height" style={height === undefined ? undefined : { height }}>
      <div ref={inner}>{children}</div>
    </div>
  );
}
