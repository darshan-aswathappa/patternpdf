package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Smallest output - halves image resolution and uses aggressive JPEG
 * quality.
 */
public final class HeavyCompression implements CompressionStrategy {

    static final float JPEG_QUALITY = 0.45f;
    static final double SCALE = 0.5;

    @Override
    public CompressionLevel level() {
        return CompressionLevel.HEAVY;
    }

    @Override
    public void compress(PDDocument document, PdfEngine engine) {
        engine.recompressImages(document, JPEG_QUALITY, SCALE);
    }
}
