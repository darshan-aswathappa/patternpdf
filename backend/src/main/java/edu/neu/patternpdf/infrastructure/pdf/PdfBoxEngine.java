package edu.neu.patternpdf.infrastructure.pdf;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.multipdf.Splitter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

/**
 * Pattern: Adapter — Role: Adapter (adaptee: Apache PDFBox 3)
 * Why: Translates our {@link PdfEngine} vocabulary into PDFBox calls and converts PDFBox's checked
 * IOExceptions into {@link PdfProcessingException}, keeping every operation library-agnostic.
 */
@Component
public class PdfBoxEngine implements PdfEngine {

    private static final int FULL_TURN = 360;
    private static final int QUARTER_TURN = 90;

    @Override
    public PDDocument load(byte[] content) {
        try {
            return Loader.loadPDF(content);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read PDF: " + e.getMessage(), e);
        }
    }

    @Override
    public PdfInspection inspect(byte[] content) {
        try (PDDocument doc = Loader.loadPDF(content)) {
            if (doc.isEncrypted()) {
                return PdfInspection.encryptedDocument();
            }
            return PdfInspection.ok(doc.getNumberOfPages());
        } catch (InvalidPasswordException e) {
            return PdfInspection.encryptedDocument();
        } catch (IOException | RuntimeException e) {
            return PdfInspection.corruptedDocument(e.getMessage());
        }
    }

    @Override
    public PDDocument createDocument() {
        return new PDDocument();
    }

    @Override
    public int pageCount(PDDocument document) {
        return document.getNumberOfPages();
    }

    @Override
    public void appendDocument(PDDocument target, PDDocument source) {
        try {
            new PDFMergerUtility().appendDocument(target, source);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not merge documents", e);
        }
    }

    @Override
    public PDDocument extractPages(PDDocument source, PageRange range) {
        if (range.end() > source.getNumberOfPages()) {
            throw new IllegalArgumentException("Page range " + range + " exceeds document length "
                    + source.getNumberOfPages());
        }
        Splitter splitter = new Splitter();
        splitter.setStartPage(range.start());
        splitter.setEndPage(range.end());
        splitter.setSplitAtPage(range.length());
        try {
            List<PDDocument> parts = splitter.split(source);
            return parts.get(0);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not extract pages " + range, e);
        }
    }

    @Override
    public void rotatePage(PDDocument document, int pageNumber, int degrees) {
        if (degrees % QUARTER_TURN != 0) {
            throw new IllegalArgumentException("Rotation must be a multiple of 90, got " + degrees);
        }
        PDPage page = document.getPage(pageNumber - 1);
        int rotation = Math.floorMod(page.getRotation() + degrees, FULL_TURN);
        page.setRotation(rotation);
    }

    @Override
    public void recompressImages(PDDocument document, float jpegQuality, double scale) {
        try {
            new ImageRecompressor(document, jpegQuality, scale).run();
        } catch (IOException e) {
            throw new PdfProcessingException("Could not recompress images", e);
        }
    }

    @Override
    public BufferedImage renderPage(PDDocument document, int pageIndex, int dpi) {
        try {
            return new PDFRenderer(document).renderImageWithDPI(pageIndex, dpi, ImageType.RGB);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not render page " + (pageIndex + 1), e);
        }
    }

    @Override
    public PDDocument imagesToPdf(List<byte[]> images, PageSize pageSize) {
        PDDocument document = new PDDocument();
        try {
            ImagePageWriter writer = new ImagePageWriter(document, pageSize);
            for (int i = 0; i < images.size(); i++) {
                writer.addPage(images.get(i), "image-" + (i + 1));
            }
            return document;
        } catch (IOException | RuntimeException e) {
            closeQuietly(document);
            throw new PdfProcessingException("Could not build PDF from images", e);
        }
    }

    @Override
    public byte[] toBytes(PDDocument document) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new PdfProcessingException("Could not save PDF", e);
        }
    }

    private static void closeQuietly(PDDocument document) {
        try {
            document.close();
        } catch (IOException ignored) {
            // best effort: the original failure is more important
        }
    }
}
