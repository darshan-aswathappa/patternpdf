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
    <div className="notice space-y-3">
      <p className="notice-text">
        Passwords are never stored. Enter them again to re-run this job.
      </p>
      {secrets.map((secret) => {
        const id = `rerun-${jobId}-${secret.path}`;
        return (
          <div key={secret.path}>
            <label htmlFor={id} className="field-label">
              {secret.label}
              {secret.required && <span className="field-required"> *</span>}
            </label>
            <input
              id={id}
              type="password"
              autoComplete="new-password"
              value={values[secret.path] ?? ''}
              onChange={(e) => setValues({ ...values, [secret.path]: e.target.value })}
              className="field-input max-w-xs"
            />
          </div>
        );
      })}
      <div className="flex gap-2">
        <button
          type="button"
          onClick={submit}
          disabled={busy || missing}
          className="pill-btn pill-btn--sm"
        >
          Re-run now
        </button>
        <button type="button" onClick={onCancel} className="pill-btn-secondary pill-btn--sm">
          Never mind
        </button>
      </div>
    </div>
  );
}
