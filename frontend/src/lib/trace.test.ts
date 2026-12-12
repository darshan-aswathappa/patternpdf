import type { TraceStep } from '../api/types';
import { buildTrail, countByPattern, mergeSteps } from './trace';

const step = (seq: number, pattern: string): TraceStep => ({
  seq,
  pattern,
  role: 'role',
  site: 'Site.method',
  detail: `step ${seq}`,
  thread: 'main',
  atMillis: seq,
});

describe('mergeSteps', () => {
  it('keeps steps in order whatever order they arrive in', () => {
    const merged = mergeSteps([step(3, 'state')], [step(1, 'facade'), step(2, 'factory')]);
    expect(merged.map((s) => s.seq)).toEqual([1, 2, 3]);
  });

  it('ignores a step it already has, so a replay and a live event cannot double up', () => {
    const merged = mergeSteps([step(1, 'facade'), step(2, 'factory')], [step(2, 'factory')]);
    expect(merged).toHaveLength(2);
  });

  it('does not change the lists it was given', () => {
    const known = [step(2, 'factory')];
    mergeSteps(known, [step(1, 'facade')]);
    expect(known).toHaveLength(1);
  });
});

describe('buildTrail', () => {
  it('collapses consecutive steps of the same pattern and remembers where each run began', () => {
    const trail = buildTrail([
      step(1, 'facade'),
      step(2, 'decorator'),
      step(3, 'decorator'),
      step(4, 'decorator'),
      step(5, 'state'),
      step(6, 'decorator'),
    ]);
    expect(trail).toEqual([
      { pattern: 'facade', count: 1, firstSeq: 1 },
      { pattern: 'decorator', count: 3, firstSeq: 2 },
      { pattern: 'state', count: 1, firstSeq: 5 },
      { pattern: 'decorator', count: 1, firstSeq: 6 },
    ]);
  });

  it('is empty for an empty trace', () => {
    expect(buildTrail([])).toEqual([]);
  });
});

describe('countByPattern', () => {
  it('counts every step of each pattern, not only consecutive ones', () => {
    expect(countByPattern([step(1, 'state'), step(2, 'adapter'), step(3, 'state')])).toEqual({
      state: 2,
      adapter: 1,
    });
  });
});
