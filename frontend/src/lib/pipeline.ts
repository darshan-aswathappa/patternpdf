import type { InputKind, OutputKind, SubmitPipelineRequest, ToolDescriptor } from '../api/types';
import { firstMissingRequired, initialValues, toRequestOptions, type FormValues } from './options';

export const MAX_PIPELINE_STEPS = 10;

/** A step being edited in the pipeline builder. `id` is only for React keys and drag & drop. */
export interface PipelineStep {
  id: string;
  tool: ToolDescriptor;
  values: FormValues;
}

let nextId = 0;

export function newStep(tool: ToolDescriptor): PipelineStep {
  nextId += 1;
  return { id: `step-${nextId}`, tool, values: initialValues(tool.options) };
}

const OUTPUT_LABEL: Record<OutputKind, string> = {
  PDF: 'a PDF',
  PROTECTED_PDF: 'a password-protected PDF',
  ZIP: 'a ZIP archive',
  TEXT: 'a text file',
};

/** Mirrors ToolDescriptor.InputKind.accepts on the server. */
export function accepts(input: InputKind, produced: OutputKind): boolean {
  if (input === 'PDF') return produced === 'PDF';
  if (input === 'PROTECTED_PDF') return produced === 'PDF' || produced === 'PROTECTED_PDF';
  return false;
}

/**
 * The first problem that would stop the pipeline from running, or null. The server's PipelineBuilder
 * applies the same rules; checking here just gives instant feedback while editing.
 */
export function pipelineProblem(steps: PipelineStep[], fileCount: number): string | null {
  if (steps.length === 0) return 'Add at least one step.';
  if (steps.length > MAX_PIPELINE_STEPS) return `Use at most ${MAX_PIPELINE_STEPS} steps.`;
  const first = steps[0].tool;
  if (fileCount < first.minInputs || fileCount > first.maxInputs) {
    const expected =
      first.minInputs === first.maxInputs
        ? `exactly ${first.minInputs}`
        : `${first.minInputs}–${first.maxInputs}`;
    return `Step 1 (${first.name}) needs ${expected} file(s); you have ${fileCount}.`;
  }
  for (let i = 1; i < steps.length; i += 1) {
    const previous = steps[i - 1].tool;
    const tool = steps[i].tool;
    const prefix = `Step ${i + 1} (${tool.name}) cannot follow ${previous.name}`;
    if (tool.minInputs > 1) return `${prefix}: it needs several files, so it can only be first.`;
    if (!accepts(tool.inputKind, previous.outputKind)) {
      return `${prefix}: ${previous.name} produces ${OUTPUT_LABEL[previous.outputKind]}.`;
    }
  }
  for (let i = 0; i < steps.length; i += 1) {
    const missing = firstMissingRequired(steps[i].tool.options, steps[i].values);
    if (missing) return `Step ${i + 1} (${steps[i].tool.name}): "${missing}" is required.`;
  }
  return null;
}

export function toPipelineRequest(fileIds: string[], steps: PipelineStep[]): SubmitPipelineRequest {
  return {
    inputFileIds: fileIds,
    steps: steps.map((s) => ({
      type: s.tool.type,
      options: toRequestOptions(s.tool.options, s.values),
    })),
  };
}

/** Tool names by type, for labelling steps in progress and history. */
export function toolNames(tools: ToolDescriptor[] | undefined): Record<string, string> {
  return Object.fromEntries((tools ?? []).map((t) => [t.type, t.name]));
}
