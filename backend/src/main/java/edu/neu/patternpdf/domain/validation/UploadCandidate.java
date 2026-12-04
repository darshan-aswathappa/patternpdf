package edu.neu.patternpdf.domain.validation;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfInspection;

/**
 * An uploaded file travelling down the validation chain. The detected type and the (expensive) PDF
 * inspection are computed once and shared by every handler. Thread-confined: one instance per upload.
 */
public final class UploadCandidate {

    private final String originalName;
    private final String declaredContentType;
    private final byte[] content;
    private final DetectedType detectedType;
    private final boolean allowEncrypted;
    private PdfInspection inspection;

    public UploadCandidate(String originalName, String declaredContentType, byte[] content) {
        this(originalName, declaredContentType, content, false);
    }

    /**
     * @param allowEncrypted true only for uploads meant for a tool that unlocks protected PDFs
     */
    public UploadCandidate(String originalName, String declaredContentType, byte[] content, boolean allowEncrypted) {
        this.originalName = originalName == null || originalName.isBlank() ? "upload" : originalName;
        this.declaredContentType = declaredContentType;
        this.content = content;
        this.detectedType = DetectedType.sniff(content);
        this.allowEncrypted = allowEncrypted;
    }

    public boolean allowsEncrypted() {
        return allowEncrypted;
    }

    public String originalName() {
        return originalName;
    }

    public String declaredContentType() {
        return declaredContentType;
    }

    public byte[] content() {
        return content;
    }

    public long size() {
        return content.length;
    }

    public DetectedType detectedType() {
        return detectedType;
    }

    public boolean isPdf() {
        return detectedType == DetectedType.PDF;
    }

    /** Lazily parses the PDF once; subsequent handlers reuse the result. */
    public PdfInspection inspection(PdfEngine engine) {
        if (inspection == null) {
            inspection = engine.inspect(content);
        }
        return inspection;
    }
}
