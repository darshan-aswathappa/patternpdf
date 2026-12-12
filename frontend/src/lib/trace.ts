import type { TraceStep } from '../api/types';

/** Adds new steps to what is already known: no duplicates (by seq), always in order. */
export function mergeSteps(
  known: readonly TraceStep[],
  incoming: readonly TraceStep[],
): TraceStep[] {
  const bySeq = new Map<number, TraceStep>();
  for (const step of [...known, ...incoming]) bySeq.set(step.seq, step);
  return [...bySeq.values()].sort((a, b) => a.seq - b.seq);
}

/** A run of consecutive steps that belong to the same pattern. */
export interface TrailStop {
  pattern: string;
  count: number;
  /** seq of the first step of the run, so a click can jump there. */
  firstSeq: number;
}

/** The order in which patterns were visited, with repeats collapsed: Facade → Factory → Decorator ×3 … */
export function buildTrail(steps: readonly TraceStep[]): TrailStop[] {
  const trail: TrailStop[] = [];
  for (const step of steps) {
    const last = trail[trail.length - 1];
    if (last && last.pattern === step.pattern) {
      trail[trail.length - 1] = { ...last, count: last.count + 1 };
    } else {
      trail.push({ pattern: step.pattern, count: 1, firstSeq: step.seq });
    }
  }
  return trail;
}

/** How many steps each pattern has taken part in. */
export function countByPattern(steps: readonly TraceStep[]): Record<string, number> {
  const counts: Record<string, number> = {};
  for (const step of steps) counts[step.pattern] = (counts[step.pattern] ?? 0) + 1;
  return counts;
}
