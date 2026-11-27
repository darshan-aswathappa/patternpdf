package edu.neu.patternpdf.domain.operation;

/** Thrown at a cancellation checkpoint when the job's worker thread was interrupted. */
public class OperationCancelledException extends RuntimeException {

    public OperationCancelledException() {
        super("Operation was cancelled");
    }
}
