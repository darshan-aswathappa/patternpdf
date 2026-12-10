import { useState } from 'react';
import { api } from '../api/client';
import type { FileDto } from '../api/types';
import { errorText } from '../lib/errors';
import { formatBytes } from '../lib/format';

/** Downloads one output file, with its own busy and error state. */
export function DownloadButton({ file }: { file: FileDto }) {
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const download = async () => {
    setBusy(true);
    setError(null);
    try {
      await api.downloadFile(file);
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };
  return (
    <li className="flex flex-wrap items-center gap-3">
      <button
        type="button"
        onClick={download}
        disabled={busy}
        className="rounded-md bg-emerald-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-emerald-700 disabled:opacity-60"
      >
        {busy ? 'Downloading…' : `Download ${file.originalName}`}
      </button>
      <span className="text-xs text-slate-500">{formatBytes(file.sizeBytes)}</span>
      {error && <span className="text-xs text-rose-600">{error}</span>}
    </li>
  );
}
