package edu.neu.patternpdf.infrastructure.pdf;

import java.awt.image.BufferedImage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Adapter — Role: Target
 * Why: Operations and validators depend on this narrow interface instead of the PDFBox API, so the
 * library can be swapped or mocked without touching any operation.
 */
public interface PdfEngine {

    /** Parses a PDF. The caller owns (and must close) the returned document. */
    PDDocument load(byte[] content);

    /** Parses a PDF defensively and reports encryption / corruption / page count without throwing. */
    PdfInspection inspect(byte[] content);

    PDDocument createDocument();

    int pageCount(PDDocument document);

    /** Appends every page of {@code source} to {@code target}; the source must stay open until target is saved. */
    void appendDocument(PDDocument target, PDDocument source);

    /** Copies the pages of a 1-based, inclusive range into a new document. */
    PDDocument extractPages(PDDocument source, PageRange range);

    /** Adds {@code degrees} (a multiple of 90) to the rotation of a 1-based page. */
    void rotatePage(PDDocument document, int pageNumber, int degrees);

    /** Re-encodes embedded raster images as JPEG at the given quality and scale (0 &lt; scale &lt;= 1). */
    void recompressImages(PDDocument document, float jpegQuality, double scale);

    BufferedImage renderPage(PDDocument document, int pageIndex, int dpi);

    /** Builds a new document with one page per image. */
    PDDocument imagesToPdf(List<byte[]> images, PageSize pageSize);

    byte[] toBytes(PDDocument document);
}
