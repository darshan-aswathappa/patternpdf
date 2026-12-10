import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import type { JobDto, SubmitJobRequest, SubmitPipelineRequest } from './types';

export const queryKeys = {
  tools: ['tools'] as const,
  history: ['history'] as const,
  job: (id: string) => ['job', id] as const,
};

export function useTools() {
  return useQuery({ queryKey: queryKeys.tools, queryFn: api.listTools, staleTime: 5 * 60_000 });
}

export function useUploadFiles(allowEncrypted = false) {
  return useMutation({ mutationFn: (files: File[]) => api.uploadFiles(files, allowEncrypted) });
}

export function useSubmitJob() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (request: SubmitJobRequest) => api.submitJob(request),
    onSuccess: (job: JobDto) => client.setQueryData(queryKeys.job(job.id), job),
  });
}

export function useSubmitPipeline() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (request: SubmitPipelineRequest) => api.submitPipeline(request),
    onSuccess: (job: JobDto) => client.setQueryData(queryKeys.job(job.id), job),
  });
}

export function useHistory() {
  return useQuery({ queryKey: queryKeys.history, queryFn: () => api.history() });
}

export function useRerunJob() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, secrets }: { id: string; secrets?: Record<string, string> }) =>
      api.rerunJob(id, secrets),
    onSuccess: (job: JobDto) => {
      client.setQueryData(queryKeys.job(job.id), job);
      void client.invalidateQueries({ queryKey: queryKeys.history });
    },
  });
}

export function useCancelJob() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.cancelJob(id),
    onSuccess: (job: JobDto) => client.setQueryData(queryKeys.job(job.id), job),
  });
}
