import { arrayMove } from '@dnd-kit/sortable';

export type Rotation = 0 | 90 | 180 | 270;

export interface PageItem {
  /** 1-based page number in the uploaded PDF. */
  readonly page: number;
  /** Clockwise degrees added to the page. */
  readonly rotation: Rotation;
}

/**
 * Pattern: Memento - Role: Memento
 * Why: an immutable snapshot of the whole page layout (order, rotations, deletions). Every edit below returns a
 * new snapshot and never changes an old one, so the caretaker (`useUndoRedo`) can keep them as they are and
 * restore any of them without knowing what is inside.
 */
export type PageLayoutMemento = readonly PageItem[];

/** The layout of an untouched PDF: every page, in order, unrotated. */
export function initialLayout(pageCount: number): PageLayoutMemento {
  return Array.from({ length: Math.max(0, pageCount) }, (_, index) => ({
    page: index + 1,
    rotation: 0,
  }));
}

export function rotatePage(
  layout: PageLayoutMemento,
  page: number,
  degrees: 90 | -90,
): PageLayoutMemento {
  return layout.map((item) =>
    item.page === page ? { page, rotation: normalize(item.rotation + degrees) } : item,
  );
}

function normalize(degrees: number): Rotation {
  return (((degrees % 360) + 360) % 360) as Rotation;
}

export function removePage(layout: PageLayoutMemento, page: number): PageLayoutMemento {
  return layout.filter((item) => item.page !== page);
}

/** Moves the page at position {@code from} to position {@code to} (0-based positions in the layout). */
export function movePage(layout: PageLayoutMemento, from: number, to: number): PageLayoutMemento {
  if (from === to || from < 0 || to < 0 || from >= layout.length || to >= layout.length) {
    return layout;
  }
  return arrayMove([...layout], from, to);
}

/** The page plan the backend's Organize tool takes, e.g. "3:90,1,2". Pages left out are deleted. */
export function toPlan(layout: PageLayoutMemento): string {
  return layout
    .map((item) => (item.rotation === 0 ? `${item.page}` : `${item.page}:${item.rotation}`))
    .join(',');
}

/** True when the layout is exactly what the PDF already is, so applying it would change nothing. */
export function isUnchanged(layout: PageLayoutMemento, pageCount: number): boolean {
  return (
    layout.length === pageCount &&
    layout.every((item, i) => item.page === i + 1 && item.rotation === 0)
  );
}
