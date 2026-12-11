package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Strategy - Role: Strategy
 * Why: The compression level is chosen by the user at runtime; each level is
 * one interchangeable algorithm.
 */
public interface CompressionStrategy {

    CompressionLevel level();

    void compress(PDDocument document, PdfEngine engine);
}
