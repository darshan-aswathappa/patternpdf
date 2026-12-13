import { useMemo, useState } from 'react';
import { DemoStage } from '../components/patterns/DemoStage';
import { ScenarioPicker } from '../components/patterns/ScenarioPicker';
import { Section } from '../components/Section';
import { useDemoRun } from '../hooks/useDemoRun';
import { SCENARIOS, findScenario } from '../lib/patternScenarios';

/** An interactive tour: run a real job and watch which design pattern does what, step by step. */
export function PatternsPage() {
  const [scenario, setScenario] = useState(SCENARIOS[0]);
  const demo = useDemoRun();

  // what is lit up follows the run being watched, not the card that is highlighted for the next one
  const watched = (demo.scenarioId && findScenario(demo.scenarioId)) || scenario;
  const expected = useMemo(() => new Set(watched.patterns), [watched]);

  return (
    <div>
      <header className="page-head">
        <div>
          <h1 className="page-title">Patterns</h1>
          <p className="page-intro">
            See the design patterns behind PatternPDF at work. Pick a run and press the button. The
            server records which pattern does what, step by step, and you can replay it at your own
            pace.
          </p>
        </div>
      </header>
      <Section index={1} title="Choose a run">
        <ScenarioPicker
          selected={scenario}
          onSelect={setScenario}
          onRun={() => demo.run(scenario)}
          busy={demo.phase === 'starting'}
          error={demo.error}
        />
      </Section>
      <Section index={2} title="Watch it happen">
        <DemoStage key={demo.runId} jobId={demo.jobId} expected={expected} />
      </Section>
    </div>
  );
}
