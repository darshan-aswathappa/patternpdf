import { SCENARIOS, type Scenario } from '../../lib/patternScenarios';

interface ScenarioPickerProps {
  selected: Scenario;
  onSelect: (scenario: Scenario) => void;
  onRun: () => void;
  busy: boolean;
  error: string | null;
}

export function ScenarioPicker({ selected, onSelect, onRun, busy, error }: ScenarioPickerProps) {
  return (
    <div>
      <div className="scenario-grid" role="radiogroup" aria-label="Demo run">
        {SCENARIOS.map((scenario) => {
          const active = scenario.id === selected.id;
          return (
            <button
              key={scenario.id}
              type="button"
              role="radio"
              aria-checked={active}
              className={`scenario-card${active ? ' is-selected' : ''}`}
              onClick={() => onSelect(scenario)}
            >
              <span className="scenario-title">{scenario.title}</span>
              <span className="scenario-blurb">{scenario.blurb}</span>
            </button>
          );
        })}
      </div>
      <div className="action-bar">
        <button type="button" className="pill-btn" onClick={onRun} disabled={busy}>
          {busy ? 'Starting…' : 'Run it for real'}
        </button>
        <span className="hint">
          Uses {selected.files.map((f) => `${f.name} (${f.pages} pages)`).join(' and ')}, bundled
          with the app. The server runs the job and records each step.
        </span>
      </div>
      {error && (
        <p role="alert" className="alert" style={{ marginTop: 16 }}>
          {error}
        </p>
      )}
    </div>
  );
}
