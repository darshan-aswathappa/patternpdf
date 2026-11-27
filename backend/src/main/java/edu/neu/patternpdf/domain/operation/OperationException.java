package edu.neu.patternpdf.domain.operation;

/** A user-facing problem detected while running an operation (bad inputs, out-of-range pages, ...). */
public class OperationException extends RuntimeException {

    public OperationException(String message) {
        super(message);
    }
}
