import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useCancelJob, useSubmitJob, useTools, useUploadFiles } from '../api/queries';
import type { FileDto } from '../api/types';
import { Dropzone } from '../components/Dropzone';
import { ErrorMessage } from '../components/ErrorMessage';
import { FileList } from '../components/FileList';
import { JobProgress } from '../components/JobProgress';
import { Loading } from '../components/Loading';
import { PageOrganizer } from '../components/PageOrganizer';
import { Section } from '../components/Section';
import { ToolIcon } from '../components/ToolIcon';
import { useJobEvents } from '../hooks/useJobEvents';
import { isTerminal } from '../hooks/useJobStatus';
import { useUndoRedo } from '../hooks/useUndoRedo';
import { errorText } from '../lib/errors';
import {
  initialLayout,
  isUnchanged,
  movePage,
  removePage,
  rotatePage,
  toPlan,
} from '../lib/pageLayout';
import { toolTint } from '../lib/toolTint';

const TYPE = 'organize';

/**
 * Visual page organizer. Pages can be reordered, turned and deleted with unlimited undo / redo; "Apply" sends the
 * final page plan to the backend Organize tool, which runs as a normal job.
 */
export function OrganizePage() {
  const { data: tools, isPending, error: toolsError } = useTools();
  const tool = tools?.find((t) => t.type === TYPE);
  const [file, setFile] = useState<FileDto | null>(null);
  const [jobId, setJobId] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const history = useUndoRedo(initialLayout(0));

  const upload = useUploadFiles();
  const submit = useSubmitJob();
  const cancel = useCancelJob();
  const { data: job, error: jobError } = useJobEvents(jobId);
  const running = jobId !== null && !isTerminal(job);
  const pageCount = file?.pageCount ?? 0;
  const layout = history.value;

  const { undo, redo } = history;
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (!(event.metaKey || event.ctrlKey) || running) return;
      const key = event.key.toLowerCase();
      if (key === 'z') {
        event.preventDefault();
        if (event.shiftKey) redo();
        else undo();
      } else if (key === 'y') {
        event.preventDefault();
        redo();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [undo, redo, running]);

  const handleFiles = (dropped: File[]) => {
    setFormError(null);
    upload.mutate(dropped, {
      onSuccess: ([uploaded]) => {
        if (!uploaded || !uploaded.pageCount) {
          setFormError('Could not read the page count of that PDF.');
          return;
        }
        setFile(uploaded);
        setJobId(null);
        submit.reset();
        cancel.reset();
        history.reset(initialLayout(uploaded.pageCount));
      },
    });
  };

  const handleApply = () => {
    setFormError(null);
    if (!file) {
      setFormError('Add a PDF first.');
      return;
    }
    if (layout.length === 0) {
      setFormError('Every page is deleted. Undo or reset to keep at least one.');
      return;
    }
    cancel.reset();
    submit.mutate(
      { type: TYPE, inputFileIds: [file.id], options: { plan: toPlan(layout) } },
      { onSuccess: (created) => setJobId(created.id) },
    );
  };

  const handleReset = () => {
    setFile(null);
    setJobId(null);
    setFormError(null);
    history.reset(initialLayout(0));
    upload.reset();
    submit.reset();
    cancel.reset();
  };

  const error =
    formError ??
    (upload.error && errorText(upload.error)) ??
    (submit.error && errorText(submit.error)) ??
    (jobError && `Lost track of the job: ${errorText(jobError)}`);
  const deleted = pageCount - layout.length;
  const unchanged = file !== null && isUnchanged(layout, pageCount);

  return (
    <div className="workspace--narrow">
      <Link to="/" className="back-link">
        ← All tools
      </Link>
      <div className="page-head">
        <div className="flex items-start gap-5">
          <span className={`tool-badge tool-badge--${toolTint(TYPE)}`}>
            <ToolIcon type={TYPE} />
          </span>
          <div>
            <h1 className="page-title">Organize Pages</h1>
            <p className="page-intro">
              Reorder, rotate and delete pages, then apply the result as a new PDF.
            </p>
          </div>
        </div>
      </div>

      {isPending && <Loading what="tools" />}
      {toolsError && <ErrorMessage message={`Could not load tools: ${errorText(toolsError)}`} />}
      {tools && !tool && <ErrorMessage message="The Organize tool is not available." />}

      {tool && (
        <>
          <Section index={1} title="File">
            <Dropzone
              inputKind="PDF"
              multiple={false}
              disabled={running || upload.isPending}
              onFiles={handleFiles}
            />
            <p className="hint" role="status">
              {upload.isPending ? 'Uploading…' : 'Needs exactly 1 file.'}
            </p>
            {file && (
              <FileList
                files={[file]}
                reorderable={false}
                disabled={running}
                onReorder={() => undefined}
                onRemove={handleReset}
              />
            )}
          </Section>

          {file && (
            <Section index={2} title="Pages">
              <div className="organizer-toolbar">
                <button
                  type="button"
                  className="pill-btn-secondary pill-btn--sm"
                  onClick={history.undo}
                  disabled={running || !history.canUndo}
                >
                  Undo
                </button>
                <button
                  type="button"
                  className="pill-btn-secondary pill-btn--sm"
                  onClick={history.redo}
                  disabled={running || !history.canRedo}
                >
                  Redo
                </button>
                <button
                  type="button"
                  className="text-btn"
                  onClick={() => history.reset(initialLayout(pageCount))}
                  disabled={running || unchanged}
                >
                  Reset all
                </button>
                <span className="hint organizer-count" role="status">
                  {layout.length} of {pageCount} page{pageCount === 1 ? '' : 's'} kept
                  {deleted > 0 ? ` · ${deleted} deleted` : ''}
                </span>
              </div>
              {layout.length === 0 ? (
                <p className="muted">All pages are deleted. Undo or reset to bring them back.</p>
              ) : (
                <PageOrganizer
                  layout={layout}
                  disabled={running}
                  onMove={(from, to) => history.commit(movePage(layout, from, to))}
                  onRotate={(page, degrees) => history.commit(rotatePage(layout, page, degrees))}
                  onDelete={(page) => history.commit(removePage(layout, page))}
                />
              )}
              <p className="hint">
                Drag a page, or use the arrows. Ctrl/⌘+Z undoes, Ctrl/⌘+Shift+Z redoes.
              </p>
            </Section>
          )}

          {error && (
            <div className="mt-4">
              <ErrorMessage message={error} />
            </div>
          )}

          <div className="action-bar">
            <button
              type="button"
              onClick={handleApply}
              disabled={running || submit.isPending || upload.isPending || !file || unchanged}
              className="pill-btn"
            >
              {submit.isPending ? 'Submitting…' : 'Apply'}
            </button>
            {jobId && !running && (
              <button type="button" onClick={handleReset} className="pill-btn-secondary">
                Start over
              </button>
            )}
          </div>
          {file && unchanged && !jobId && (
            <p className="hint">Change the order, rotate or delete a page to enable Apply.</p>
          )}

          {job && (
            <div className="mt-6">
              <JobProgress
                job={job}
                onCancel={() => cancel.mutate(job.id)}
                cancelling={cancel.isPending}
                cancelError={cancel.error ? errorText(cancel.error) : null}
              />
            </div>
          )}
        </>
      )}
    </div>
  );
}
