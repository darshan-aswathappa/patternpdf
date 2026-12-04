package edu.neu.patternpdf.infrastructure.pdf;

/** Visible size of a page in PDF points (1/72 inch). */
public record PageBox(float width, float height) {

    public PageBox {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Page size must be positive, got " + width + "x" + height);
        }
    }
}
