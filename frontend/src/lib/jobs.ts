import type { JobDto } from '../api/types';

/** "Compress PDF", or "Merge PDFs → Add Watermark" for a pipeline. */
export function jobTitle(job: JobDto, toolNames: Record<string, string> = {}): string {
  const name = (type: string) => toolNames[type] ?? type;
  if (job.type !== 'pipeline') return name(job.type);
  const steps = (job.options.steps as { type: string }[] | undefined) ?? [];
  return steps.length > 0 ? steps.map((s) => name(s.type)).join(' → ') : 'Pipeline';
}

/** "Step 2 of 4: Add Watermark" for pipelines; null for single-tool jobs. */
export function describeStep(job: JobDto, toolNames: Record<string, string> = {}): string | null {
  if (job.totalSteps === null || job.currentStep === null || job.totalSteps < 2) return null;
  const type = job.stepType ?? '';
  const name = toolNames[type] ?? type;
  return `Step ${job.currentStep} of ${job.totalSteps}${name ? `: ${name}` : ''}`;
}
