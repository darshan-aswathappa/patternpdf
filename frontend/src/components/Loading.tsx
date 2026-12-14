/** A loading line that screen readers announce. Reads like terminal output: "Loading tools…". */
export function Loading({ what }: { what: string }) {
  return (
    <p role="status" aria-live="polite" className="muted loading-note">
      Loading {what}…
    </p>
  );
}

/** Placeholder cards shown in the tool grid while the tool list loads. */
export function ToolGridSkeleton({ count = 8 }: { count?: number }) {
  return (
    <section className="tool-grid" aria-busy="true" aria-label="Loading tools">
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="tool-card-skeleton" aria-hidden="true" />
      ))}
    </section>
  );
}
