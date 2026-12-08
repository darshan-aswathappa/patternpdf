import type { OptionDescriptor } from '../api/types';
import { isOptionVisible, type FormValues } from '../lib/options';

interface OptionsFormProps {
  options: OptionDescriptor[];
  values: FormValues;
  onChange: (name: string, value: string) => void;
  disabled?: boolean;
  /** Prefix for element ids, so several forms (pipeline steps) can share a page. */
  idPrefix?: string;
}

const inputClass =
  'mt-1 block w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm shadow-sm ' +
  'focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500 disabled:bg-slate-100';

const INPUT_TYPE: Record<Exclude<OptionDescriptor['kind'], 'SELECT'>, string> = {
  NUMBER: 'number',
  TEXT: 'text',
  PASSWORD: 'password',
};

function OptionField({
  option,
  value,
  onChange,
  disabled,
  idPrefix,
}: {
  option: OptionDescriptor;
  value: string;
  onChange: (value: string) => void;
  disabled?: boolean;
  idPrefix: string;
}) {
  const id = `${idPrefix}-${option.name}`;
  const helpId = option.help ? `${id}-help` : undefined;
  const common = {
    id,
    name: option.name,
    value,
    disabled,
    required: option.required,
    'aria-describedby': helpId,
    className: inputClass,
  };

  return (
    <div>
      <label htmlFor={id} className="block text-sm font-medium text-slate-700">
        {option.label}
        {option.required && <span className="text-rose-600"> *</span>}
      </label>
      {option.kind === 'SELECT' ? (
        <select {...common} onChange={(e) => onChange(e.target.value)}>
          {!option.required && <option value="">—</option>}
          {option.choices.map((c) => (
            <option key={c.value} value={c.value}>
              {c.label}
            </option>
          ))}
        </select>
      ) : (
        <input
          {...common}
          type={INPUT_TYPE[option.kind]}
          min={option.kind === 'NUMBER' ? 0 : undefined}
          autoComplete={option.kind === 'PASSWORD' ? 'new-password' : undefined}
          onChange={(e) => onChange(e.target.value)}
        />
      )}
      {option.help && (
        <p id={helpId} className="mt-1 text-xs text-slate-500">
          {option.help}
        </p>
      )}
    </div>
  );
}

/** Renders a form generically from the tool's option descriptors (served by GET /api/tools). */
export function OptionsForm({
  options,
  values,
  onChange,
  disabled,
  idPrefix = 'opt',
}: OptionsFormProps) {
  const visible = options.filter((o) => isOptionVisible(o, values));
  if (visible.length === 0) {
    return <p className="text-sm text-slate-500">This tool has no options.</p>;
  }
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      {visible.map((option) => (
        <OptionField
          key={option.name}
          option={option}
          value={values[option.name] ?? ''}
          onChange={(value) => onChange(option.name, value)}
          disabled={disabled}
          idPrefix={idPrefix}
        />
      ))}
    </div>
  );
}
