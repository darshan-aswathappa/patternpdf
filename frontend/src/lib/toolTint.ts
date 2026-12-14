export type ToolTint = 'lilac' | 'blush' | 'sky' | 'sage';

const TINT: Record<string, ToolTint> = {
  merge: 'lilac',
  split: 'blush',
  rotate: 'sage',
  compress: 'sky',
  'pdf-to-images': 'lilac',
  'images-to-pdf': 'sage',
  organize: 'lilac',
  'scan-metadata': 'sky',
  'strip-metadata': 'blush',
};

/** Card colour for a tool; tools without their own colour use sage. */
export function toolTint(type: string): ToolTint {
  return TINT[type] ?? 'sage';
}
