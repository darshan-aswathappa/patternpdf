package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Keeps full resolution and only re-encodes images at high JPEG quality -
 * smallest visible change.
 */
public final class LightCompression implements CompressionStrategy {

    static final float JPEG_QUALITY = 0.85f;
    static final double SCALE = 1.0;

    @Override
    public CompressionLevel level() {
        return CompressionLevel.LIGHT;
    }

    @Override
    public void compress(PDDocument document, PdfEngine engine) {
        engine.recompressImages(document, JPEG_QUALITY, SCALE);
    }
}
