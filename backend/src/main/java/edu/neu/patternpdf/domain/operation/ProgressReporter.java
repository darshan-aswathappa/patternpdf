package edu.neu.patternpdf.domain.operation;

/**
 * Callback through which operations report progress (0–100). Phase 1 writes it to the job row; Phase 2
 * turns it into events. Reporting is also a cancellation checkpoint.
 */
@FunctionalInterface
public interface ProgressReporter {

    ProgressReporter NO_OP = percent -> { };

    void report(int percent);

    /** A multi-step operation (pipeline) is starting step {@code step} of {@code total}. Default: ignored. */
    default void stepStarted(int step, int total, String type) {
        // single operations have no steps
    }

    /** Step {@code step} of {@code total} finished. Default: ignored. */
    default void stepCompleted(int step, int total, String type) {
        // single operations have no steps
    }

    /** Throws {@link OperationCancelledException} if the running thread has been asked to stop. */
    default void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new OperationCancelledException();
        }
    }
}
