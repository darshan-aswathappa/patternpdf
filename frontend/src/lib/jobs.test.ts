import type { JobDto } from '../api/types';
import { jobFixture } from '../test/fixtures';
import { describeStep, jobTitle } from './jobs';

const job = (fields: Partial<JobDto>): JobDto =>
  jobFixture({ type: 'pipeline', status: 'PROCESSING', progress: 50, ...fields });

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

  it('titles pipelines by their steps and single jobs by their tool', () => {
    const names = { merge: 'Merge PDFs', compress: 'Compress PDF' };
    expect(
      jobTitle(job({ options: { steps: [{ type: 'merge' }, { type: 'compress' }] } }), names),
    ).toBe('Merge PDFs → Compress PDF');
    expect(jobTitle(job({ type: 'compress' }), names)).toBe('Compress PDF');
    expect(jobTitle(job({ type: 'rotate' }), names)).toBe('rotate');
    expect(jobTitle(job({ options: {} }))).toBe('Pipeline');
  });

  it('says nothing for single-tool jobs', () => {
    expect(describeStep(job({}))).toBeNull();
    expect(describeStep(job({ currentStep: 1, totalSteps: 1, stepType: 'merge' }))).toBeNull();
  });
});
