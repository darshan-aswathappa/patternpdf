import { useState } from 'react';
import type { SecretOption } from '../api/types';

interface RerunFormProps {
  jobId: string;
  secrets: SecretOption[];
  busy: boolean;
  onSubmit: (values: Record<string, string>) => void;
  onCancel: () => void;
}

/** Asks again for the passwords a job used, since the server never stores them. */
export function RerunForm({ jobId, secrets, busy, onSubmit, onCancel }: RerunFormProps) {
  const [values, setValues] = useState<Record<string, string>>({});
  const missing = secrets.some((s) => s.required && !(values[s.path] ?? '').trim());

  const submit = () => {
    const filled = Object.fromEntries(
      Object.entries(values).filter(([, value]) => value.trim() !== ''),
    );
    onSubmit(filled);
  };

  return (
    <div className="space-y-3 rounded-md border border-amber-200 bg-amber-50 p-3">
      <p className="text-xs text-amber-900">
        Passwords are never stored. Enter them again to re-run this job.
      </p>
      {secrets.map((secret) => {
        const id = `rerun-${jobId}-${secret.path}`;
        return (
          <div key={secret.path}>
            <label htmlFor={id} className="block text-xs font-medium text-slate-700">
              {secret.label}
              {secret.required && <span className="text-rose-600"> *</span>}
            </label>
            <input
              id={id}
              type="password"
              autoComplete="new-password"
              value={values[secret.path] ?? ''}
              onChange={(e) => setValues({ ...values, [secret.path]: e.target.value })}
              className="mt-1 block w-full max-w-xs rounded-md border border-slate-300 bg-white px-2 py-1 text-sm"
            />
          </div>
        );
      })}
      <div className="flex gap-2">
        <button
          type="button"
          onClick={submit}
          disabled={busy || missing}
          className="rounded-md bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-700 disabled:opacity-60"
        >
          Re-run now
        </button>
        <button
          type="button"
          onClick={onCancel}
          className="rounded-md border border-slate-300 px-3 py-1.5 text-xs text-slate-700 hover:bg-white"
        >
          Never mind
        </button>
      </div>
    </div>
  );
}
