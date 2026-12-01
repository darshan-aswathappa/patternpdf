package edu.neu.patternpdf.infrastructure.pdf;

/** Result of a defensive parse of an uploaded PDF. */
public record PdfInspection(boolean encrypted, boolean corrupted, int pageCount, String problem) {

    public static PdfInspection ok(int pageCount) {
        return new PdfInspection(false, false, pageCount, null);
    }

    public static PdfInspection encryptedDocument() {
        return new PdfInspection(true, false, 0, "document is password protected");
    }

    public static PdfInspection corruptedDocument(String problem) {
        return new PdfInspection(false, true, 0, problem);
    }
}
