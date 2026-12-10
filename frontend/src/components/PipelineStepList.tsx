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
import type { PipelineStep } from '../lib/pipeline';
import { OptionsForm } from './OptionsForm';

interface PipelineStepListProps {
  steps: PipelineStep[];
  disabled?: boolean;
  onChange: (steps: PipelineStep[]) => void;
}

function StepCard({
  step,
  index,
  disabled,
  onValue,
  onRemove,
}: {
  step: PipelineStep;
  index: number;
  disabled?: boolean;
  onValue: (name: string, value: string) => void;
  onRemove: () => void;
}) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: step.id,
    disabled,
  });
  const style = { transform: CSS.Transform.toString(transform), transition };

  return (
    <li
      ref={setNodeRef}
      style={style}
      aria-label={`Step ${index + 1}: ${step.tool.name}`}
      className={`step-card${isDragging ? ' is-dragging' : ''}`}
    >
      <div className="step-card-head">
        <button
          type="button"
          className="drag-handle"
          aria-label={`Reorder step ${index + 1}`}
          {...attributes}
          {...listeners}
        >
          ⠿
        </button>
        <span className="section-index">Step {String(index + 1).padStart(2, '0')}</span>
        <span className="row-title flex-1">{step.tool.name}</span>
        <button
          type="button"
          onClick={onRemove}
          disabled={disabled}
          className="text-btn"
          aria-label={`Remove step ${index + 1}`}
        >
          Remove
        </button>
      </div>
      <OptionsForm
        options={step.tool.options}
        values={step.values}
        disabled={disabled}
        idPrefix={step.id}
        onChange={onValue}
      />
    </li>
  );
}

/** Ordered, drag-sortable pipeline steps, each with its own inline options form. */
export function PipelineStepList({ steps, disabled, onChange }: PipelineStepListProps) {
  const sensors = useSensors(
    useSensor(PointerSensor),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  );

  const handleDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return;
    const from = steps.findIndex((s) => s.id === active.id);
    const to = steps.findIndex((s) => s.id === over.id);
    onChange(arrayMove(steps, from, to));
  };

  if (steps.length === 0) {
    return <p className="muted">No steps yet. Add a tool below.</p>;
  }

  return (
    <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={handleDragEnd}>
      <SortableContext items={steps.map((s) => s.id)} strategy={verticalListSortingStrategy}>
        <ol className="stack" aria-label="Pipeline steps">
          {steps.map((step, index) => (
            <StepCard
              key={step.id}
              step={step}
              index={index}
              disabled={disabled}
              onRemove={() => onChange(steps.filter((s) => s.id !== step.id))}
              onValue={(name, value) =>
                onChange(
                  steps.map((s) =>
                    s.id === step.id ? { ...s, values: { ...s.values, [name]: value } } : s,
                  ),
                )
              }
            />
          ))}
        </ol>
      </SortableContext>
    </DndContext>
  );
}
