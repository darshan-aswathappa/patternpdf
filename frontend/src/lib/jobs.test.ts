import type { JobDto } from '../api/types';
import { describeStep } from './jobs';

const job = (fields: Partial<JobDto>): JobDto => ({
  id: 'j',
  type: 'pipeline',
  status: 'PROCESSING',
  progress: 50,
  currentStep: null,
  totalSteps: null,
  stepType: null,
  outputFiles: [],
  errorMessage: null,
  cached: false,
  createdAt: '',
  startedAt: null,
  finishedAt: null,
  ...fields,
});

describe('describeStep', () => {
  it('labels pipeline steps with the tool name', () => {
    expect(
      describeStep(job({ currentStep: 2, totalSteps: 4, stepType: 'watermark' }), {
        watermark: 'Add Watermark',
      }),
    ).toBe('Step 2 of 4: Add Watermark');
  });

  it('falls back to the tool type when the name is unknown', () => {
    expect(describeStep(job({ currentStep: 1, totalSteps: 3, stepType: 'merge' }))).toBe(
      'Step 1 of 3: merge',
    );
  });

  it('says nothing for single-tool jobs', () => {
    expect(describeStep(job({}))).toBeNull();
    expect(describeStep(job({ currentStep: 1, totalSteps: 1, stepType: 'merge' }))).toBeNull();
  });
});
