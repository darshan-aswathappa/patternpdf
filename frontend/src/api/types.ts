export interface FileDto {
  id: string;
  originalName: string;
  contentType: string;
  sizeBytes: number;
  pageCount: number | null;
}

/** PASSWORD values are secret: the server never stores or returns them. */
export type OptionKind = 'SELECT' | 'NUMBER' | 'TEXT' | 'PASSWORD';

export interface OptionChoice {
  value: string;
  label: string;
}

export interface OptionDescriptor {
  name: string;
  label: string;
  kind: OptionKind;
  required: boolean;
  defaultValue: string | null;
  choices: OptionChoice[];
  help: string | null;
  visibleWhen: { option: string; equals: string } | null;
}

/** PROTECTED_PDF tools also accept password-protected PDFs. */
export type InputKind = 'PDF' | 'IMAGE' | 'PROTECTED_PDF';

/** What a tool produces; decides which pipeline steps may follow it. */
export type OutputKind = 'PDF' | 'PROTECTED_PDF' | 'ZIP' | 'TEXT';

export interface ToolDescriptor {
  type: string;
  name: string;
  description: string;
  inputKind: InputKind;
  minInputs: number;
  maxInputs: number;
  options: OptionDescriptor[];
  outputKind: OutputKind;
}

export type JobStatus = 'QUEUED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'CANCELLED';

export const TERMINAL_STATUSES: readonly JobStatus[] = ['COMPLETED', 'FAILED', 'CANCELLED'];

/** A password a re-run needs again (the server never stores them). */
export interface SecretOption {
  path: string;
  label: string;
  required: boolean;
}

export interface JobDto {
  id: string;
  /** A tool type, or "pipeline". */
  type: string;
  status: JobStatus;
  progress: number;
  /** Pipelines only: the running (or last) step, 1-based. */
  currentStep: number | null;
  totalSteps: number | null;
  stepType: string | null;
  outputFiles: FileDto[];
  errorMessage: string | null;
  /** True when the outputs came from the server's result cache instead of being computed again. */
  cached: boolean;
  /** Normalized options without passwords; for pipelines `{ steps: [{ type, options }] }`. */
  options: Record<string, unknown>;
  inputFileIds: string[];
  canRerun: boolean;
  rerunOf: string | null;
  secretOptions: SecretOption[];
  createdAt: string;
  startedAt: string | null;
  finishedAt: string | null;
}

export type OptionValues = Record<string, string | number>;

export interface SubmitJobRequest {
  type: string;
  inputFileIds: string[];
  options: OptionValues;
}

/** Payload of the `progress` server-sent event. */
export interface JobProgressEvent {
  jobId: string;
  percent: number;
  step: number | null;
  totalSteps: number | null;
  stepType: string | null;
}

export interface PipelineStepRequest {
  type: string;
  options: OptionValues;
}

export interface SubmitPipelineRequest {
  inputFileIds: string[];
  steps: PipelineStepRequest[];
}

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
}

/** One moment of a demo job at which a design pattern did its work (GET /jobs/{id}/trace, `trace` event). */
export interface TraceStep {
  seq: number;
  /** Key into the pattern catalog, e.g. "template-method". */
  pattern: string;
  role: string;
  site: string;
  detail: string;
  thread: string;
  atMillis: number;
}
