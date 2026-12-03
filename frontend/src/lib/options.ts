import type { OptionDescriptor, OptionValues } from '../api/types';

export type FormValues = Record<string, string>;

export function initialValues(options: OptionDescriptor[]): FormValues {
  return Object.fromEntries(options.map((o) => [o.name, o.defaultValue ?? '']));
}

export function isOptionVisible(option: OptionDescriptor, values: FormValues): boolean {
  if (!option.visibleWhen) return true;
  return values[option.visibleWhen.option] === option.visibleWhen.equals;
}

/** Returns the label of the first visible required option that has no value, or null. */
export function firstMissingRequired(
  options: OptionDescriptor[],
  values: FormValues,
): string | null {
  const missing = options.find(
    (o) => o.required && isOptionVisible(o, values) && (values[o.name] ?? '').trim() === '',
  );
  return missing ? missing.label : null;
}

/** Converts form strings into the request payload, keeping only visible, non-empty options. */
export function toRequestOptions(options: OptionDescriptor[], values: FormValues): OptionValues {
  const result: OptionValues = {};
  options.forEach((o) => {
    const raw = (values[o.name] ?? '').trim();
    if (!isOptionVisible(o, values) || raw === '') return;
    result[o.name] = o.kind === 'NUMBER' ? Number(raw) : raw;
  });
  return result;
}
