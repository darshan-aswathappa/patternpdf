export interface FileDto {
  id: string;
  originalName: string;
  contentType: string;
  sizeBytes: number;
  pageCount: number | null;
}

export type OptionKind = 'SELECT' | 'NUMBER' | 'TEXT';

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

export type InputKind = 'PDF' | 'IMAGE';

export interface ToolDescriptor {
  type: string;
  name: string;
  description: string;
  inputKind: InputKind;
  minInputs: number;
  maxInputs: number;
  options: OptionDescriptor[];
}

export type JobStatus = 'QUEUED' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'CANCELLED';

export const TERMINAL_STATUSES: readonly JobStatus[] = ['COMPLETED', 'FAILED', 'CANCELLED'];

export interface JobDto {
  id: string;
  type: string;
  status: JobStatus;
  progress: number;
  outputFiles: FileDto[];
  errorMessage: string | null;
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

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
}
