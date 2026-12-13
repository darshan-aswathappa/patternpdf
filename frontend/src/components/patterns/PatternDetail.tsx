import type { TraceStep } from '../../api/types';
import { KIND_LABEL, findPattern } from '../../lib/patternCatalog';
import { SmoothHeight } from './SmoothHeight';

interface PatternDetailProps {
  patternId: string;
  /** Steps shown so far for this pattern in the current run. */
  seen: TraceStep[];
  onJump: (seq: number) => void;
}

export function PatternDetail({ patternId, seen, onJump }: PatternDetailProps) {
  const pattern = findPattern(patternId);
  if (!pattern) return null;
  return (
    <article className="pattern-detail" aria-label={`${pattern.name} pattern`}>
      <SmoothHeight>
        <div key={pattern.id} className="detail-body">
          <p className="board-kind">{KIND_LABEL[pattern.kind]}</p>
          <h3 className="pattern-name">{pattern.name}</h3>
          <p className="pattern-usage">{pattern.usage}</p>
          <p className="pattern-during">
            <span className="detail-label">Used during</span> {pattern.during}
          </p>
          {pattern.caveat && (
            <p className="pattern-caveat">
              <span className="detail-label">Good to know</span> {pattern.caveat}
            </p>
          )}
          <h4 className="detail-label">Who does what</h4>
          <ul className="participants">
            {pattern.participants.map((p) => (
              <li key={p.name}>
                <code>{p.name}</code>
                <span className="participant-role">{p.role}</span>
              </li>
            ))}
          </ul>
          <h4 className="detail-label">Where in the code</h4>
          <ul className="file-list">
            {pattern.files.map((file) => (
              <li key={file}>
                <code>{file}</code>
              </li>
            ))}
          </ul>
          {seen.length > 0 && (
            <>
              <h4 className="detail-label">In this run</h4>
              <ul className="seen-list">
                {seen.map((step) => (
                  <li key={step.seq}>
                    <button type="button" className="text-btn" onClick={() => onJump(step.seq)}>
                      #{step.seq} {step.site}
                    </button>
                  </li>
                ))}
              </ul>
            </>
          )}
        </div>
      </SmoothHeight>
    </article>
  );
}
