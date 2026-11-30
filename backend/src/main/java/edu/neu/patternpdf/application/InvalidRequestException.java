package edu.neu.patternpdf.application;

/** A request is well-formed but semantically invalid (wrong number or kind of inputs, ...). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
