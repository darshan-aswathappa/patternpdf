import {
  DndContext,
  KeyboardSensor,
  PointerSensor,
  closestCenter,
  useSensor,
  useSensors,
  type DragEndEvent,
} from '@dnd-kit/core';
import {
  SortableContext,
  rectSortingStrategy,
  sortableKeyboardCoordinates,
  useSortable,
} from '@dnd-kit/sortable';
import { CSS } from '@dnd-kit/utilities';
import type { PageItem, PageLayoutMemento } from '../lib/pageLayout';

interface PageOrganizerProps {
  layout: PageLayoutMemento;
  disabled?: boolean;
  onMove: (from: number, to: number) => void;
  onRotate: (page: number, degrees: 90 | -90) => void;
  onDelete: (page: number) => void;
}

interface TileProps {
  item: PageItem;
  position: number;
  total: number;
  disabled?: boolean;
  onMove: (from: number, to: number) => void;
  onRotate: (page: number, degrees: 90 | -90) => void;
  onDelete: (page: number) => void;
}

function PageTile({ item, position, total, disabled, onMove, onRotate, onDelete }: TileProps) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: item.page,
    disabled,
  });
  const style = { transform: CSS.Transform.toString(transform), transition };
  const label = `page ${item.page}`;

  return (
    <li
      ref={setNodeRef}
      style={style}
      className={`page-tile${isDragging ? ' is-dragging' : ''}`}
      aria-label={`Position ${position + 1}: ${label}${item.rotation ? `, turned ${item.rotation} degrees` : ''}`}
    >
      <button
        type="button"
        className="page-sheet-wrap"
        aria-label={`Drag ${label}`}
        disabled={disabled}
        {...attributes}
        {...listeners}
      >
        <span className="page-sheet" style={{ transform: `rotate(${item.rotation}deg)` }}>
          <span className="page-sheet-number">{item.page}</span>
        </span>
      </button>
      <div className="page-tile-actions">
        <button
          type="button"
          className="text-btn"
          disabled={disabled || position === 0}
          onClick={() => onMove(position, position - 1)}
          aria-label={`Move ${label} earlier`}
        >
          ←
        </button>
        <button
          type="button"
          className="text-btn"
          disabled={disabled}
          onClick={() => onRotate(item.page, -90)}
          aria-label={`Rotate ${label} left`}
        >
          ↺
        </button>
        <button
          type="button"
          className="text-btn"
          disabled={disabled}
          onClick={() => onRotate(item.page, 90)}
          aria-label={`Rotate ${label} right`}
        >
          ↻
        </button>
        <button
          type="button"
          className="text-btn"
          disabled={disabled}
          onClick={() => onDelete(item.page)}
          aria-label={`Delete ${label}`}
        >
          ✕
        </button>
        <button
          type="button"
          className="text-btn"
          disabled={disabled || position === total - 1}
          onClick={() => onMove(position, position + 1)}
          aria-label={`Move ${label} later`}
        >
          →
        </button>
      </div>
    </li>
  );
}

/**
 * Pattern: Memento — Role: Originator
 * Why: shows the current layout and reports each edit as a plain callback; the parent turns every edit into a new
 * snapshot. It owns no history itself. Pages can be dragged or moved with the arrow buttons.
 */
export function PageOrganizer({
  layout,
  disabled,
  onMove,
  onRotate,
  onDelete,
}: PageOrganizerProps) {
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  );

  const handleDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return;
    const from = layout.findIndex((item) => item.page === active.id);
    const to = layout.findIndex((item) => item.page === over.id);
    onMove(from, to);
  };

  return (
    <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={handleDragEnd}>
      <SortableContext items={layout.map((item) => item.page)} strategy={rectSortingStrategy}>
        <ul className="page-grid" aria-label="Pages in their new order">
          {layout.map((item, position) => (
            <PageTile
              key={item.page}
              item={item}
              position={position}
              total={layout.length}
              disabled={disabled}
              onMove={onMove}
              onRotate={onRotate}
              onDelete={onDelete}
            />
          ))}
        </ul>
      </SortableContext>
    </DndContext>
  );
}
