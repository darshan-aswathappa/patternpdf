import { byType } from '../test/fixtures';
import { accepts, newStep, pipelineProblem, toPipelineRequest, toolNames } from './pipeline';

const steps = (...types: string[]) => types.map((t) => newStep(byType(t)));

describe('pipeline rules', () => {
  it('accepts the four-step demo pipeline once required options are filled', () => {
    const chain = steps('merge', 'watermark', 'compress', 'encrypt');
    expect(pipelineProblem(chain, 2)).toBe('Step 2 (Add Watermark): "Watermark text" is required.');
    chain[1].values.text = 'DRAFT';
    chain[3].values.userPassword = 'pw';
    expect(pipelineProblem(chain, 2)).toBeNull();
  });

  it('needs at least one step and the right number of files for the first one', () => {
    expect(pipelineProblem([], 1)).toBe('Add at least one step.');
    expect(pipelineProblem(steps('merge'), 1)).toBe(
      'Step 1 (Merge PDFs) needs 2–50 file(s); you have 1.',
    );
    expect(pipelineProblem(steps('compress'), 2)).toBe(
      'Step 1 (Compress PDF) needs exactly 1 file(s); you have 2.',
    );
  });

  it('rejects any step after a text or zip output', () => {
    expect(pipelineProblem(steps('extract-text', 'compress'), 1)).toBe(
      'Step 2 (Compress PDF) cannot follow Extract Text: Extract Text produces a text file.',
    );
    expect(pipelineProblem(steps('split', 'compress'), 1)).toContain('produces a ZIP archive');
  });

  it('only lets Remove Password follow Encrypt', () => {
    const encrypted = steps('encrypt', 'remove-password');
    encrypted[0].values.userPassword = 'pw';
    expect(pipelineProblem(encrypted, 1)).toBeNull();
    expect(pipelineProblem(steps('encrypt', 'compress'), 1)).toContain(
      'produces a password-protected PDF',
    );
  });

  it('keeps multi-file and image tools at the front', () => {
    expect(pipelineProblem(steps('compress', 'merge'), 1)).toContain('can only be first');
    expect(pipelineProblem(steps('compress', 'images-to-pdf'), 1)).toContain('cannot follow');
  });

  it('mirrors the server input rules', () => {
    expect(accepts('PDF', 'PDF')).toBe(true);
    expect(accepts('PDF', 'PROTECTED_PDF')).toBe(false);
    expect(accepts('PROTECTED_PDF', 'PROTECTED_PDF')).toBe(true);
    expect(accepts('IMAGE', 'PDF')).toBe(false);
  });

  it('builds the request with each step’s visible options', () => {
    const chain = steps('merge', 'watermark');
    chain[1].values.text = '  DRAFT ';
    expect(toPipelineRequest(['a', 'b'], chain)).toEqual({
      inputFileIds: ['a', 'b'],
      steps: [
        { type: 'merge', options: {} },
        { type: 'watermark', options: { text: 'DRAFT' } },
      ],
    });
  });

  it('gives every step a unique id and maps tool names', () => {
    const [a, b] = steps('compress', 'compress');
    expect(a.id).not.toBe(b.id);
    expect(toolNames([byType('merge')])).toEqual({ merge: 'Merge PDFs' });
    expect(toolNames(undefined)).toEqual({});
  });
});
