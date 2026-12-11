import { getClientId } from '../lib/clientId';
import { filenameFromDisposition } from '../lib/format';
import type {
  FileDto,
  JobDto,
  ProblemDetail,
  SubmitJobRequest,
  SubmitPipelineRequest,
  ToolDescriptor,
  TraceStep,
} from './types';

export const API_BASE = '/api';
const REVOKE_DELAY_MS = 10_000;

export class ApiError extends Error {
  readonly status: number;
  readonly title: string | undefined;

  constructor(status: number, message: string, title?: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.title = title;
  }
}

async function toApiError(response: Response): Promise<ApiError> {
  let problem: ProblemDetail = {};
  try {
    problem = (await response.json()) as ProblemDetail;
  } catch {
    // body was not JSON; fall back to status text
  }
  const message = problem.detail || problem.title || response.statusText || 'Request failed';
  return new ApiError(response.status, message, problem.title);
}

/** fetch wrapper that always sends the X-Client-Id header and maps ProblemDetail errors. */
export async function apiFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers);
  headers.set('X-Client-Id', getClientId());
  const response = await fetch(`${API_BASE}${path}`, { ...init, headers });
  if (!response.ok) throw await toApiError(response);
  return response;
}

async function getJson<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await apiFetch(path, init);
  return (await response.json()) as T;
}

/** EventSource cannot send headers, so the client id travels as a query parameter. */
export function jobEventsUrl(jobId: string): string {
  const clientId = encodeURIComponent(getClientId());
  return `${API_BASE}/jobs/${encodeURIComponent(jobId)}/events?clientId=${clientId}`;
}

/** Header that asks the server to record which design pattern does what for this request. */
export const DEMO_TRACE_HEADER = 'X-Demo-Trace';

export interface TraceOptions {
  /** Record the pattern trace of this job (used by the Patterns demo). */
  trace?: boolean;
}

function jsonHeaders(options: TraceOptions): Record<string, string> {
  return options.trace
    ? { 'Content-Type': 'application/json', [DEMO_TRACE_HEADER]: 'true' }
    : { 'Content-Type': 'application/json' };
}

export const api = {
  listTools: () => getJson<ToolDescriptor[]>('/tools'),

  /** allowEncrypted is only for the Remove Password tool; other uploads reject protected PDFs. */
  uploadFiles: (files: File[], allowEncrypted = false) => {
    const body = new FormData();
    files.forEach((file) => body.append('files', file));
    const query = allowEncrypted ? '?allowEncrypted=true' : '';
    return getJson<FileDto[]>(`/files${query}`, { method: 'POST', body });
  },

  submitJob: (request: SubmitJobRequest, options: TraceOptions = {}) =>
    getJson<JobDto>('/jobs', {
      method: 'POST',
      headers: jsonHeaders(options),
      body: JSON.stringify(request),
    }),

  submitPipeline: (request: SubmitPipelineRequest, options: TraceOptions = {}) =>
    getJson<JobDto>('/pipelines', {
      method: 'POST',
      headers: jsonHeaders(options),
      body: JSON.stringify(request),
    }),

  getJob: (id: string) => getJson<JobDto>(`/jobs/${encodeURIComponent(id)}`),

  getTrace: (id: string) => getJson<TraceStep[]>(`/jobs/${encodeURIComponent(id)}/trace`),

  history: (limit = 50) => getJson<JobDto[]>(`/history?limit=${limit}`),

  rerunJob: (id: string, secrets: Record<string, string> = {}, options: TraceOptions = {}) =>
    getJson<JobDto>(`/jobs/${encodeURIComponent(id)}/rerun`, {
      method: 'POST',
      headers: jsonHeaders(options),
      body: JSON.stringify({ secrets }),
    }),

  cancelJob: (id: string) =>
    getJson<JobDto>(`/jobs/${encodeURIComponent(id)}/cancel`, { method: 'POST' }),

  downloadFile: async (file: FileDto): Promise<void> => {
    const response = await apiFetch(`/files/${encodeURIComponent(file.id)}/download`);
    const blob = await response.blob();
    const name = filenameFromDisposition(
      response.headers.get('Content-Disposition'),
      file.originalName,
    );
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = name;
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    // revoking at once cancels the download in some browsers
    setTimeout(() => URL.revokeObjectURL(url), REVOKE_DELAY_MS);
  },
};
