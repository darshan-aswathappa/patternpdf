package edu.neu.patternpdf.infrastructure.pdf;

/** Unchecked wrapper for PDFBox I/O failures, so operations do not deal with library-specific exceptions. */
public class PdfProcessingException extends RuntimeException {

    public PdfProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
