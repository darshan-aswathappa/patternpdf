import type { ReactNode } from 'react';

/** A numbered workspace panel: "01  Files", "02  Options", … */
export function Section({
  index,
  title,
  children,
}: {
  index: number;
  title: string;
  children: ReactNode;
}) {
  return (
    <section className="panel" aria-label={title}>
      <div className="section-head">
        <span className="section-index">{String(index).padStart(2, '0')}</span>
        <h2 className="section-title">{title}</h2>
      </div>
      <div className="space-y-4">{children}</div>
    </section>
  );
}
