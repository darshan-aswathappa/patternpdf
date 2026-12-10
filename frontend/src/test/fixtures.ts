import type { JobDto, OptionDescriptor, ToolDescriptor } from '../api/types';

const text = (name: string, label: string, required: boolean): OptionDescriptor => ({
  name,
  label,
  kind: 'TEXT',
  required,
  defaultValue: null,
  choices: [],
  help: null,
  visibleWhen: null,
});

const tool = (fields: Partial<ToolDescriptor> & Pick<ToolDescriptor, 'type' | 'name'>) =>
  ({
    description: '',
    inputKind: 'PDF',
    minInputs: 1,
    maxInputs: 1,
    options: [],
    outputKind: 'PDF',
    ...fields,
  }) as ToolDescriptor;

/** A small, realistic tool registry for UI tests. */
export const TOOLS: ToolDescriptor[] = [
  tool({ type: 'merge', name: 'Merge PDFs', minInputs: 2, maxInputs: 50 }),
  tool({ type: 'split', name: 'Split PDF', outputKind: 'ZIP' }),
  tool({ type: 'compress', name: 'Compress PDF' }),
  tool({ type: 'images-to-pdf', name: 'Images to PDF', inputKind: 'IMAGE', maxInputs: 50 }),
  tool({
    type: 'watermark',
    name: 'Add Watermark',
    options: [text('text', 'Watermark text', true)],
  }),
  tool({
    type: 'encrypt',
    name: 'Encrypt PDF',
    outputKind: 'PROTECTED_PDF',
    options: [{ ...text('userPassword', 'Password', true), kind: 'PASSWORD' }],
  }),
  tool({ type: 'remove-password', name: 'Remove Password', inputKind: 'PROTECTED_PDF' }),
  tool({ type: 'extract-text', name: 'Extract Text', outputKind: 'TEXT' }),
  tool({ type: 'organize', name: 'Organize Pages', options: [text('plan', 'Page plan', true)] }),
];

/** A complete JobDto with sensible defaults; override what the test cares about. */
export const jobFixture = (fields: Partial<JobDto> = {}): JobDto => ({
  id: 'job-1',
  type: 'compress',
  status: 'COMPLETED',
  progress: 100,
  currentStep: null,
  totalSteps: null,
  stepType: null,
  outputFiles: [],
  errorMessage: null,
  cached: false,
  options: {},
  inputFileIds: ['in-1'],
  canRerun: false,
  rerunOf: null,
  secretOptions: [],
  createdAt: '2026-01-01T10:00:00Z',
  startedAt: '2026-01-01T10:00:01Z',
  finishedAt: '2026-01-01T10:00:03Z',
  ...fields,
});

export const byType = (type: string): ToolDescriptor => {
  const found = TOOLS.find((t) => t.type === type);
  if (!found) throw new Error(`no tool ${type}`);
  return found;
};
