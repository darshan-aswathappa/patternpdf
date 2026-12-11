package edu.neu.patternpdf.domain.pipeline;

import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.OutputArtifact;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.ProgressReporter;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Composite - Role: Composite (component: {@link PdfOperation};
 * leaves: the tools)
 * Why: A pipeline is itself a {@link PdfOperation}, so the executor, the
 * command, history and re-run treat it
 * exactly like a single tool. Output of step n becomes the input of step n+1. A
 * child can be another
 * pipeline, because children are only known through the component interface.
 * The pipeline's result counts as
 * cached only when every step was served from the cache.
 */
public final class PipelineOperation implements PdfOperation {

    public static final String TYPE = "pipeline";
    private static final Logger LOG = LoggerFactory.getLogger(PipelineOperation.class);
    private static final int FULL = 100;

    private final List<Child> children;
    private final FileStorage storage;

    /** A child operation and the options it runs with. */
    public record Child(PdfOperation operation, OperationOptions options) {
        public Child {
            Objects.requireNonNull(operation, "operation");
            Objects.requireNonNull(options, "options");
        }
    }

    public PipelineOperation(List<Child> children, FileStorage storage) {
        if (children.isEmpty()) {
            throw new IllegalArgumentException("A pipeline needs at least one step");
        }
        this.children = List.copyOf(children);
        this.storage = storage;
    }

    @Override
    public String type() {
        return TYPE;
    }

    public List<Child> children() {
        return children;
    }

    @Override
    public OperationResult apply(OperationContext ctx) {
        ProgressReporter progress = ctx.progress();
        int total = children.size();
        Trace.step(Pattern.COMPOSITE, "A pipeline", "PipelineOperation.apply",
                "A pipeline counts as one tool, so the app ran it the same way it runs a single tool. "
                        + "It now runs its " + total + " steps one after another.");
        List<InputFile> inputs = ctx.inputs();
        List<OutputArtifact> intermediates = new ArrayList<>();
        OperationResult result = null;
        boolean allCached = true;
        try {
            for (int i = 0; i < total; i++) {
                progress.checkCancelled();
                Child child = children.get(i);
                progress.stepStarted(i + 1, total, child.operation().type());
                Trace.step(Pattern.COMPOSITE, "A pipeline", "PipelineOperation.apply",
                        "Step " + (i + 1) + " of " + total + " ('" + child.operation().type() + "') runs"
                                + (i == 0 ? " on the uploaded files." : " on the previous step's result."));
                OperationContext stepContext = new OperationContext(inputs, child.options(), ctx.clientId(),
                        scaled(progress, i, total));
                result = child.operation().apply(stepContext);
                allCached &= result.cached();
                progress.stepCompleted(i + 1, total, child.operation().type());
                if (i < total - 1) {
                    intermediates.addAll(result.outputs());
                    inputs = result.outputs().stream().map(PipelineOperation::asInput).toList();
                }
            }
            return new OperationResult(result.outputs(), allCached);
        } finally {
            deleteQuietly(intermediates);
        }
    }

    /** Maps a child's 0–100 progress onto its slice of the pipeline's 0–100. */
    private static ProgressReporter scaled(ProgressReporter parent, int index, int total) {
        return percent -> parent.report((index * FULL + Math.max(0, Math.min(FULL, percent))) / total);
    }

    private static InputFile asInput(OutputArtifact output) {
        return new InputFile(null, output.storageKey(), output.metadata().originalName(),
                output.metadata().contentType(), output.metadata().sha256());
    }

    /**
     * Intermediate files are never registered or downloadable, so the composite
     * removes them.
     */
    private void deleteQuietly(List<OutputArtifact> intermediates) {
        for (OutputArtifact artifact : intermediates) {
            try {
                storage.delete(artifact.storageKey());
            } catch (RuntimeException e) {
                LOG.warn("Could not delete intermediate pipeline file {}", artifact.storageKey(), e);
            }
        }
    }
}
