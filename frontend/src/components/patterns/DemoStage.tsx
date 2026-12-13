import { useEffect, useMemo, useState } from 'react';
import { useJobEvents } from '../../hooks/useJobEvents';
import { usePatternTrace } from '../../hooks/usePatternTrace';
import { useTracePlayback } from '../../hooks/useTracePlayback';
import { buildTrail, countByPattern } from '../../lib/trace';
import { PatternBoard } from './PatternBoard';
import { PatternDetail } from './PatternDetail';
import { PlaybackBar } from './PlaybackBar';
import { RunStatus } from './RunStatus';
import { StepCard } from './StepCard';
import { TraceLog } from './TraceLog';
import { TrailStrip } from './TrailStrip';

const DEFAULT_PATTERN = 'facade';

interface DemoStageProps {
  /** The traced job to replay, or null to just browse the patterns. */
  jobId: string | null;
  expected: ReadonlySet<string>;
}

/** The board, the step on screen, the pattern's explanation, the replay controls and the transcript. */
export function DemoStage({ jobId, expected }: DemoStageProps) {
  const { steps, finished } = usePatternTrace(jobId);
  const { data: job } = useJobEvents(jobId);
  const playback = useTracePlayback(steps.length);
  const [pinned, setPinned] = useState<string | null>(null);

  // Jumping back must not forget where the run has been: the route and the transcript keep everything the replay
  // has reached so far, and only the "you are here" marker moves. Starting over (back to 0) clears it.
  const [reached, setReached] = useState(0);
  const reachedNow = playback.shown === 0 ? 0 : Math.max(reached, playback.shown);
  useEffect(() => setReached(reachedNow), [reachedNow]);

  const visible = useMemo(() => steps.slice(0, playback.shown), [steps, playback.shown]);
  const explored = useMemo(() => steps.slice(0, reachedNow), [steps, reachedNow]);
  const current = visible.length > 0 ? visible[visible.length - 1] : null;
  const counts = useMemo(() => countByPattern(visible), [visible]);
  const trail = useMemo(() => buildTrail(explored), [explored]);

  // the explanation follows the replay, until the viewer clicks a pattern to hold it
  useEffect(() => setPinned(null), [playback.shown]);
  const focus = pinned ?? current?.pattern ?? DEFAULT_PATTERN;

  const select = (id: string) => {
    playback.pause();
    setPinned(id);
  };
  const jumpToSeq = (seq: number) => {
    const index = steps.findIndex((step) => step.seq === seq);
    if (index >= 0) playback.jumpTo(index + 1);
  };

  return (
    <div className="demo-stage">
      {job && <RunStatus job={job} />}
      <TrailStrip trail={trail} currentSeq={current?.seq ?? null} onJump={jumpToSeq} />
      <div className="stage">
        <PatternBoard
          counts={counts}
          current={current?.pattern ?? null}
          selected={focus}
          expected={expected}
          onSelect={select}
        />
        <div className="stage-side">
          <StepCard step={current} index={playback.shown} total={steps.length} />
          <PatternDetail
            patternId={focus}
            seen={visible.filter((step) => step.pattern === focus)}
            onJump={jumpToSeq}
          />
        </div>
      </div>
      {jobId !== null && (
        <>
          <PlaybackBar playback={playback} total={steps.length} complete={finished} />
          <TraceLog steps={explored} currentSeq={current?.seq ?? null} onSelect={jumpToSeq} />
        </>
      )}
    </div>
  );
}
