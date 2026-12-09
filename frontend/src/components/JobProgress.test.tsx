import { render, screen } from '@testing-library/react';
import type { JobDto } from '../api/types';
import { JobProgress } from './JobProgress';

const job = (fields: Partial<JobDto>): JobDto => ({
  id: 'j1',
  type: 'compress',
  status: 'COMPLETED',
  progress: 100,
  currentStep: null,
  totalSteps: null,
  stepType: null,
  outputFiles: [
    {
      id: 'f1',
      originalName: 'doc-compress.pdf',
      contentType: 'application/pdf',
      sizeBytes: 2048,
      pageCount: 1,
    },
  ],
  errorMessage: null,
  cached: false,
  createdAt: '2026-01-01T00:00:00Z',
  startedAt: null,
  finishedAt: null,
  ...fields,
});

const noop = () => {};

describe('JobProgress', () => {
  it('says when a result came from the cache', () => {
    render(
      <JobProgress
        job={job({ cached: true })}
        onCancel={noop}
        cancelling={false}
        cancelError={null}
      />,
    );
    expect(screen.getByText(/Served instantly from cache/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Download doc-compress.pdf/ })).toBeInTheDocument();
  });

  it('stays quiet about the cache for fresh results', () => {
    render(<JobProgress job={job({})} onCancel={noop} cancelling={false} cancelError={null} />);
    expect(screen.queryByText(/from cache/)).not.toBeInTheDocument();
  });

  it('labels the running pipeline step with the tool name', () => {
    render(
      <JobProgress
        job={job({
          status: 'PROCESSING',
          progress: 60,
          currentStep: 2,
          totalSteps: 4,
          stepType: 'watermark',
        })}
        toolNames={{ watermark: 'Add Watermark' }}
        onCancel={noop}
        cancelling={false}
        cancelError={null}
      />,
    );
    expect(screen.getByText(/Step 2 of 4: Add Watermark/)).toBeInTheDocument();
    expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '60');
    expect(screen.getByRole('button', { name: 'Cancel' })).toBeInTheDocument();
  });
});
