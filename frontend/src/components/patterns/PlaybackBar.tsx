import { SPEEDS, type TracePlayback } from '../../hooks/useTracePlayback';

interface PlaybackBarProps {
  playback: TracePlayback;
  total: number;
  /** The server has recorded every step of the run. */
  complete: boolean;
}

export function PlaybackBar({ playback, total, complete }: PlaybackBarProps) {
  const empty = total === 0;
  return (
    <div className="playbar" role="group" aria-label="Replay controls">
      {playback.playing && !playback.atEnd ? (
        <button type="button" className="pill-btn-secondary pill-btn--sm" onClick={playback.pause}>
          Pause
        </button>
      ) : (
        <button
          type="button"
          className="pill-btn pill-btn--sm"
          onClick={playback.play}
          disabled={empty}
        >
          {playback.atEnd ? 'Replay' : 'Play'}
        </button>
      )}
      <button
        type="button"
        className="pill-btn-secondary pill-btn--sm"
        onClick={playback.stepBack}
        disabled={empty || playback.shown === 0}
      >
        Back
      </button>
      <button
        type="button"
        className="pill-btn-secondary pill-btn--sm"
        onClick={playback.stepForward}
        disabled={empty || playback.shown >= total}
      >
        Next step
      </button>
      <button type="button" className="text-btn" onClick={playback.restart} disabled={empty}>
        Restart
      </button>
      <span className="playbar-speed" role="group" aria-label="Speed">
        {SPEEDS.map((speed) => (
          <button
            key={speed}
            type="button"
            className={`text-btn${playback.speed === speed ? ' is-active' : ''}`}
            aria-pressed={playback.speed === speed}
            onClick={() => playback.setSpeed(speed)}
          >
            {speed}×
          </button>
        ))}
      </span>
      <span className="section-index playbar-count">
        {playback.shown} / {total}
        {!complete && !empty ? ' (still recording)' : ''}
      </span>
    </div>
  );
}
