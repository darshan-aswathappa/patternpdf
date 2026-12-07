import { useQuery } from '@tanstack/react-query';
import { api } from '../api/client';
import { queryKeys } from '../api/queries';
import { TERMINAL_STATUSES, type JobDto } from '../api/types';

export const JOB_POLL_INTERVAL_MS = 1000;

export function isTerminal(job: JobDto | undefined): boolean {
  return job !== undefined && TERMINAL_STATUSES.includes(job.status);
}

/**
 * Polls GET /api/jobs/{id} every second until the job reaches a terminal status.
 *
 * Pattern: none. This is plain Phase 1 polling. Pages now use useJobEvents (SSE), which is where the
 * frontend Observer pattern lives; it reuses these helpers and falls back to polling if SSE fails.
 */
export function useJobStatus(jobId: string | null) {
  return useQuery({
    queryKey: queryKeys.job(jobId ?? 'none'),
    queryFn: () => api.getJob(jobId as string),
    enabled: jobId !== null,
    refetchInterval: (query) => (isTerminal(query.state.data) ? false : JOB_POLL_INTERVAL_MS),
  });
}
