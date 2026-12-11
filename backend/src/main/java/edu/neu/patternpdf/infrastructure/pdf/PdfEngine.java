package edu.neu.patternpdf.infrastructure.pdf;

import java.awt.image.BufferedImage;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Adapter - Role: Target
 * Why: Operations and validators depend on this narrow interface instead of the
 * PDFBox API, so the
 * library can be swapped or mocked without touching any operation.
 */
public interface PdfEngine {

    /** Parses a PDF. The caller owns (and must close) the returned document. */
    PDDocument load(byte[] content);

    /**
     * Parses a (possibly password-protected) PDF with the given password; fails
     * clearly on a wrong password.
     */
    PDDocument load(byte[] content, String password);

    /**
     * Parses a PDF defensively and reports encryption / corruption / page count
     * without throwing.
     */
    PdfInspection inspect(byte[] content);

    PDDocument createDocument();

    int pageCount(PDDocument document);

    /**
     * Appends every page of {@code source} to {@code target}; the source must stay
     * open until target is saved.
     */
    void appendDocument(PDDocument target, PDDocument source);

    /** Copies the pages of a 1-based, inclusive range into a new document. */
    PDDocument extractPages(PDDocument source, PageRange range);

    /**
     * Builds a new document from the given 1-based pages, in that order; the source
     * must stay open until saved.
     */
    PDDocument selectPages(PDDocument source, List<Integer> pageNumbers);

    /**
     * Adds {@code degrees} (a multiple of 90) to the rotation of a 1-based page.
     */
    void rotatePage(PDDocument document, int pageNumber, int degrees);

    /**
     * Re-encodes embedded raster images as JPEG at the given quality and scale (0
     * &lt; scale &lt;= 1).
     */
    void recompressImages(PDDocument document, float jpegQuality, double scale);

    BufferedImage renderPage(PDDocument document, int pageIndex, int dpi);

    /** Visible (crop box) size of a 1-based page. */
    PageBox pageBox(PDDocument document, int pageNumber);

    /**
     * Width in points of {@code text} in the built-in font; fails if the font
     * cannot draw a character.
     */
    float textWidth(String text, float fontSize, boolean bold);

    /** Draws the stamp's text over the existing content of a 1-based page. */
    void stampText(PDDocument document, int pageNumber, TextStamp stamp);

    /** Protects the document with AES-256 when it is next saved. */
    void encrypt(PDDocument document, EncryptionSettings settings);

    /**
     * Drops all passwords and permission restrictions when the document is next
     * saved.
     */
    void removeSecurity(PDDocument document);

    /** Plain text of the given 1-based page ranges, in order. */
    String extractText(PDDocument document, List<PageRange> ranges);

    /** Builds a new document with one page per image. */
    PDDocument imagesToPdf(List<byte[]> images, PageSize pageSize);

    byte[] toBytes(PDDocument document);
}
