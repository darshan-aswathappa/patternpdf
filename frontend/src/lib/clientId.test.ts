import { CLIENT_ID_KEY, getClientId, resetClientIdCache } from './clientId';

describe('getClientId', () => {
  beforeEach(() => {
    window.localStorage.clear();
    resetClientIdCache();
  });

  it('creates a UUID and persists it in localStorage', () => {
    const id = getClientId();
    expect(id).toMatch(/^[0-9a-f-]{36}$/);
    expect(window.localStorage.getItem(CLIENT_ID_KEY)).toBe(id);
  });

  it('returns the same id on subsequent calls', () => {
    expect(getClientId()).toBe(getClientId());
  });

  it('reuses an existing stored id', () => {
    window.localStorage.setItem(CLIENT_ID_KEY, 'existing-id');
    expect(getClientId()).toBe('existing-id');
  });

  it('falls back to a stable in-memory id when storage throws', () => {
    const spy = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked');
    });
    const first = getClientId();
    expect(getClientId()).toBe(first);
    spy.mockRestore();
  });
});
