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
  arrayMove,
  sortableKeyboardCoordinates,
  useSortable,
  verticalListSortingStrategy,
} from '@dnd-kit/sortable';
import { CSS } from '@dnd-kit/utilities';
import type { FileDto } from '../api/types';
import { formatBytes, formatPages } from '../lib/format';

interface FileListProps {
  files: FileDto[];
  reorderable: boolean;
  disabled?: boolean;
  onReorder: (files: FileDto[]) => void;
  onRemove: (id: string) => void;
}

function FileRow({
  file,
  index,
  reorderable,
  disabled,
  onRemove,
}: {
  file: FileDto;
  index: number;
  reorderable: boolean;
  disabled?: boolean;
  onRemove: (id: string) => void;
}) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: file.id,
    disabled: !reorderable || disabled,
  });
  const style = { transform: CSS.Transform.toString(transform), transition };

  return (
    <li ref={setNodeRef} style={style} className={`list-row${isDragging ? ' is-dragging' : ''}`}>
      {reorderable && (
        <button
          type="button"
          className="drag-handle"
          aria-label={`Reorder ${file.originalName}`}
          {...attributes}
          {...listeners}
        >
          ⠿
        </button>
      )}
      <span className="row-index">{String(index + 1).padStart(2, '0')}</span>
      <div className="min-w-0 flex-1">
        <p className="row-title truncate">{file.originalName}</p>
        <p className="hint">
          {[formatBytes(file.sizeBytes), formatPages(file.pageCount)].filter(Boolean).join(' · ')}
        </p>
      </div>
      <button
        type="button"
        onClick={() => onRemove(file.id)}
        disabled={disabled}
        className="text-btn"
        aria-label={`Remove ${file.originalName}`}
      >
        Remove
      </button>
    </li>
  );
}

/** Uploaded inputs; order matters for merge / images-to-pdf so rows are drag-sortable. */
export function FileList({ files, reorderable, disabled, onReorder, onRemove }: FileListProps) {
  const sensors = useSensors(
    useSensor(PointerSensor),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  );

  const handleDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return;
    const from = files.findIndex((f) => f.id === active.id);
    const to = files.findIndex((f) => f.id === over.id);
    onReorder(arrayMove(files, from, to));
  };

  if (files.length === 0) return null;

  return (
    <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={handleDragEnd}>
      <SortableContext items={files.map((f) => f.id)} strategy={verticalListSortingStrategy}>
        <ul className="stack" aria-label="Uploaded files">
          {files.map((file, index) => (
            <FileRow
              key={file.id}
              file={file}
              index={index}
              reorderable={reorderable}
              disabled={disabled}
              onRemove={onRemove}
            />
          ))}
        </ul>
      </SortableContext>
    </DndContext>
  );
}
