package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Balanced preset - downsamples images to 75% and re-encodes at medium
 * JPEG quality.
 */
public final class MediumCompression implements CompressionStrategy {

    static final float JPEG_QUALITY = 0.65f;
    static final double SCALE = 0.75;

    @Override
    public CompressionLevel level() {
        return CompressionLevel.MEDIUM;
    }

    @Override
    public void compress(PDDocument document, PdfEngine engine) {
        engine.recompressImages(document, JPEG_QUALITY, SCALE);
    }
}
