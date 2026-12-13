import type { TraceStep } from '../../api/types';
import { findPattern } from '../../lib/patternCatalog';
import { SmoothHeight } from './SmoothHeight';

/** The step on screen right now: which pattern, which class, and what it just did with this request. */
export function StepCard({
  step,
  index,
  total,
}: {
  step: TraceStep | null;
  index: number;
  total: number;
}) {
  const pattern = step ? findPattern(step.pattern) : undefined;
  const kind = step ? (pattern?.kind ?? 'structural') : 'empty';
  return (
    <div className={`step-now step-now--${kind}`} aria-live="polite">
      <SmoothHeight>
        {step ? (
          <div key={step.seq} className="step-body">
            <div className="step-now-head">
              <span className="step-now-pattern">{pattern?.name ?? step.pattern}</span>
              <span className="section-index">
                step {index} of {total}
              </span>
            </div>
            <p className="step-now-site">
              <code>{step.site}</code>
              <span className="step-now-role"> · {step.role}</span>
            </p>
            <p className="step-now-detail">{step.detail}</p>
            <p className="hint">thread: {step.thread}</p>
          </div>
        ) : (
          <div key="empty" className="step-body">
            <p className="muted">
              Nothing is playing. Pick a run above and press <strong>Run it for real</strong>, or
              click any pattern to read about it.
            </p>
          </div>
        )}
      </SmoothHeight>
    </div>
  );
}
