package edu.neu.patternpdf.domain.validation;

/**
 * File type detected from magic bytes - the declared Content-Type and extension
 * are not trusted.
 */
public enum DetectedType {
    PDF("application/pdf"),
    PNG("image/png"),
    JPEG("image/jpeg"),
    UNKNOWN(null);

    private static final byte[] PDF_MAGIC = { '%', 'P', 'D', 'F', '-' };
    private static final byte[] PNG_MAGIC = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };
    private static final byte[] JPEG_MAGIC = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
    private static final int PDF_HEADER_WINDOW = 1024;

    private final String contentType;

    DetectedType(String contentType) {
        this.contentType = contentType;
    }

    public String contentType() {
        return contentType;
    }

    public boolean isImage() {
        return this == PNG || this == JPEG;
    }

    static DetectedType sniff(byte[] content) {
        if (content == null || content.length == 0) {
            return UNKNOWN;
        }
        if (startsWith(content, PNG_MAGIC, 0)) {
            return PNG;
        }
        if (startsWith(content, JPEG_MAGIC, 0)) {
            return JPEG;
        }
        // the PDF spec allows junk before the header; readers accept it within the
        // first 1 KB
        int window = Math.min(content.length, PDF_HEADER_WINDOW);
        for (int i = 0; i + PDF_MAGIC.length <= window; i++) {
            if (startsWith(content, PDF_MAGIC, i)) {
                return PDF;
            }
        }
        return UNKNOWN;
    }

    private static boolean startsWith(byte[] content, byte[] magic, int offset) {
        if (content.length < offset + magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (content[offset + i] != magic[i]) {
                return false;
            }
        }
        return true;
    }
}
