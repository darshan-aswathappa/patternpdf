import { CLIENT_ID_KEY } from '../lib/clientId';
import { ApiError, api } from './client';

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('api client', () => {
  beforeEach(() => {
    window.localStorage.setItem(CLIENT_ID_KEY, 'client-123');
  });
  afterEach(() => vi.restoreAllMocks());

  it('sends the X-Client-Id header', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(jsonResponse([]));
    await api.listTools();
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/tools');
    expect(new Headers(init?.headers).get('X-Client-Id')).toBe('client-123');
  });

  it('maps ProblemDetail responses to ApiError with the detail message', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      jsonResponse({ title: 'Conflict', status: 409, detail: 'Job already completed' }, 409),
    );
    await expect(api.cancelJob('j1')).rejects.toEqual(
      expect.objectContaining({ status: 409, message: 'Job already completed' }),
    );
    await expect(api.cancelJob('j1')).rejects.toBeInstanceOf(ApiError);
  });

  it('only asks the server to accept encrypted PDFs when told to', async () => {
    const fetchMock = vi
      .spyOn(globalThis, 'fetch')
      .mockImplementation(async () => jsonResponse([]));
    const file = new File(['%PDF'], 'a.pdf', { type: 'application/pdf' });
    await api.uploadFiles([file]);
    await api.uploadFiles([file], true);
    expect(fetchMock.mock.calls[0][0]).toBe('/api/files');
    expect(fetchMock.mock.calls[1][0]).toBe('/api/files?allowEncrypted=true');
  });
});
