package edu.neu.patternpdf.domain.validation;

/** An upload failed a validation handler; carries which handler rejected it. */
public class UploadRejectedException extends RuntimeException {

    private final String validator;
    private final String fileName;

    public UploadRejectedException(String validator, String fileName, String message) {
        super(message);
        this.validator = validator;
        this.fileName = fileName;
    }

    public String validator() {
        return validator;
    }

    public String fileName() {
        return fileName;
    }
}
