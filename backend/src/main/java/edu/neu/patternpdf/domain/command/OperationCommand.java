package edu.neu.patternpdf.domain.command;

import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.ProgressReporter;
import java.util.Objects;
import java.util.UUID;

/**
 * Pattern: Command — Role: ConcreteCommand (receiver: {@link PdfOperation})
 * Why: Packages "run this operation on these inputs for this job" as an object, separating the request
 * (built by the facade) from its execution (on a pool thread, by {@link JobExecutor}). Being a value, it can be
 * queued, cancelled and — in Phase 2 — serialized to the job row and rebuilt for re-runs.
 */
public final class OperationCommand {

    private final UUID jobId;
    private final PdfOperation operation;
    private final OperationContext context;

    public OperationCommand(UUID jobId, PdfOperation operation, OperationContext context) {
        this.jobId = Objects.requireNonNull(jobId, "jobId");
        this.operation = Objects.requireNonNull(operation, "operation");
        this.context = Objects.requireNonNull(context, "context");
    }

    public UUID jobId() {
        return jobId;
    }

    public String clientId() {
        return context.clientId();
    }

    public String operationType() {
        return operation.type();
    }

    /** Runs the receiver, routing progress to the given reporter. */
    public OperationResult execute(ProgressReporter progress) {
        return operation.apply(context.withProgress(progress));
    }
}
