package edu.neu.patternpdf.domain.operation.factory;

/** The requested tool type is not registered. */
public class UnknownOperationException extends RuntimeException {

    public UnknownOperationException(String type) {
        super("Unknown operation type '" + type + "'");
    }
}
