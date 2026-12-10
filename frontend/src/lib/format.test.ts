import { formatBytes, formatDateTime, formatDuration } from './format';

describe('formatDuration', () => {
  it('shows seconds with one decimal under a minute', () => {
    expect(formatDuration('2026-01-01T10:00:00.000Z', '2026-01-01T10:00:01.400Z')).toBe('1.4 s');
  });

  it('shows minutes and seconds for longer jobs', () => {
    expect(formatDuration('2026-01-01T10:00:00Z', '2026-01-01T10:02:05Z')).toBe('2 min 5 s');
  });

  it('is empty until the job has started and finished', () => {
    expect(formatDuration(null, '2026-01-01T10:00:00Z')).toBe('');
    expect(formatDuration('2026-01-01T10:00:00Z', null)).toBe('');
    expect(formatDuration('2026-01-01T10:00:05Z', '2026-01-01T10:00:00Z')).toBe('');
  });
});

describe('other formatters', () => {
  it('formats sizes and rejects bad dates', () => {
    expect(formatBytes(2048)).toBe('2.0 KB');
    expect(formatDateTime('not a date')).toBe('');
    expect(formatDateTime('2026-01-01T10:00:00Z')).not.toBe('');
  });
});
