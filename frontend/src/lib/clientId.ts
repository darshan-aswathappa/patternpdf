export const CLIENT_ID_KEY = 'patternpdf.clientId';

let memoryClientId: string | null = null;

function generateId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });
}

/**
 * Returns this browser's anonymous client id, creating and persisting it on first use.
 * Falls back to an in-memory id when localStorage is unavailable (private mode, blocked storage).
 */
export function getClientId(): string {
  try {
    const existing = window.localStorage.getItem(CLIENT_ID_KEY);
    if (existing) return existing;
    const created = memoryClientId ?? generateId();
    window.localStorage.setItem(CLIENT_ID_KEY, created);
    memoryClientId = created;
    return created;
  } catch {
    memoryClientId = memoryClientId ?? generateId();
    return memoryClientId;
  }
}

/** Test helper: forget the in-memory fallback id. */
export function resetClientIdCache(): void {
  memoryClientId = null;
}
