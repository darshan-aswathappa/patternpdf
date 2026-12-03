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
    <li
      ref={setNodeRef}
      style={style}
      className={`flex items-center gap-3 rounded-md border border-slate-200 bg-white px-3 py-2 ${
        isDragging ? 'shadow-md' : ''
      }`}
    >
      {reorderable && (
        <button
          type="button"
          className="cursor-grab px-1 text-slate-400 hover:text-slate-600"
          aria-label={`Reorder ${file.originalName}`}
          {...attributes}
          {...listeners}
        >
          ⠿
        </button>
      )}
      <span className="w-6 text-xs tabular-nums text-slate-400">{index + 1}.</span>
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium text-slate-800">{file.originalName}</p>
        <p className="text-xs text-slate-500">
          {[formatBytes(file.sizeBytes), formatPages(file.pageCount)].filter(Boolean).join(' · ')}
        </p>
      </div>
      <button
        type="button"
        onClick={() => onRemove(file.id)}
        disabled={disabled}
        className="rounded px-2 py-1 text-xs text-slate-500 hover:bg-slate-100 hover:text-rose-600 disabled:opacity-50"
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
        <ul className="space-y-2" aria-label="Uploaded files">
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
