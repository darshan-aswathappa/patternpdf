import type { JobDto } from '../api/types';

/** "Step 2 of 4: Add Watermark" for pipelines; null for single-tool jobs. */
export function describeStep(job: JobDto, toolNames: Record<string, string> = {}): string | null {
  if (job.totalSteps === null || job.currentStep === null || job.totalSteps < 2) return null;
  const type = job.stepType ?? '';
  const name = toolNames[type] ?? type;
  return `Step ${job.currentStep} of ${job.totalSteps}${name ? `: ${name}` : ''}`;
}
