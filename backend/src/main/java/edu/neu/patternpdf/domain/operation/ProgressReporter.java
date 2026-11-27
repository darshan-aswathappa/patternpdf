package edu.neu.patternpdf.domain.operation;

/**
 * Callback through which operations report progress (0–100). Phase 1 writes it to the job row; Phase 2
 * turns it into events. Reporting is also a cancellation checkpoint.
 */
@FunctionalInterface
public interface ProgressReporter {

    ProgressReporter NO_OP = percent -> { };

    void report(int percent);

    /** Throws {@link OperationCancelledException} if the running thread has been asked to stop. */
    default void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new OperationCancelledException();
        }
    }
}
