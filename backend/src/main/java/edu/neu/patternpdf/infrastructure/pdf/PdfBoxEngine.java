package edu.neu.patternpdf.infrastructure.pdf;

import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.multipdf.Splitter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.util.Matrix;
import org.springframework.stereotype.Component;

/**
 * Pattern: Adapter - Role: Adapter (adaptee: Apache PDFBox 3)
 * Why: Translates our {@link PdfEngine} vocabulary into PDFBox calls and
 * converts PDFBox's checked
 * IOExceptions into {@link PdfProcessingException}, keeping every operation
 * library-agnostic.
 */
@Component
public class PdfBoxEngine implements PdfEngine {

    private static final int FULL_TURN = 360;
    private static final int QUARTER_TURN = 90;
    private static final int AES_256 = 256;
    private static final float GLYPH_UNITS = 1000f;
    /**
     * Moves the baseline down so text is visually centred on its placement point.
     */
    private static final float BASELINE_SHIFT = 0.35f;
    private static final PDType1Font REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    @Override
    public PDDocument load(byte[] content) {
        Trace.step(Pattern.ADAPTER, "Translator", "PdfBoxEngine.load",
                "Our code asks to 'load this PDF' (" + content.length + " bytes). This class translates that into the PDF "
                        + "library's own call, so only this one class needs to know the library.");
        try {
            return Loader.loadPDF(content);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read PDF: " + e.getMessage(), e);
        }
    }

    @Override
    public PDDocument load(byte[] content, String password) {
        try {
            return Loader.loadPDF(content, password == null ? "" : password);
        } catch (InvalidPasswordException e) {
            throw new PdfProcessingException("The password is incorrect", e);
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
    public PDDocument selectPages(PDDocument source, List<Integer> pageNumbers) {
        PDDocument target = new PDDocument();
        try {
            for (int number : pageNumbers) {
                if (number < 1 || number > source.getNumberOfPages()) {
                    throw new IllegalArgumentException("Page " + number + " is outside the document");
                }
                target.importPage(source.getPage(number - 1));
            }
            return target;
        } catch (IOException | RuntimeException e) {
            closeQuietly(target);
            if (e instanceof IllegalArgumentException illegal) {
                throw illegal;
            }
            throw new PdfProcessingException("Could not rearrange pages", e);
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
    public PageBox pageBox(PDDocument document, int pageNumber) {
        PDRectangle box = document.getPage(pageNumber - 1).getCropBox();
        return new PageBox(box.getWidth(), box.getHeight());
    }

    @Override
    public float textWidth(String text, float fontSize, boolean bold) {
        try {
            return font(bold).getStringWidth(text) / GLYPH_UNITS * fontSize;
        } catch (IllegalArgumentException e) {
            throw new PdfProcessingException("The text contains characters the built-in font cannot draw. "
                    + "Use plain Latin letters, digits and punctuation", e);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not measure text", e);
        }
    }

    @Override
    public void stampText(PDDocument document, int pageNumber, TextStamp stamp) {
        PDPage page = document.getPage(pageNumber - 1);
        PDType1Font font = font(stamp.bold());
        float width = textWidth(stamp.text(), stamp.fontSize(), stamp.bold());
        try (PDPageContentStream content = new PDPageContentStream(document, page, AppendMode.APPEND, true, true)) {
            PDExtendedGraphicsState transparency = new PDExtendedGraphicsState();
            transparency.setNonStrokingAlphaConstant(stamp.opacity());
            content.setGraphicsStateParameters(transparency);
            content.setNonStrokingColor(stamp.gray());
            for (Placement placement : stamp.placements()) {
                Matrix matrix = Matrix.getTranslateInstance(placement.centerX(), placement.centerY());
                matrix.rotate(Math.toRadians(placement.angleDegrees()));
                matrix.translate(-width / 2, -stamp.fontSize() * BASELINE_SHIFT);
                content.beginText();
                content.setFont(font, stamp.fontSize());
                content.setTextMatrix(matrix);
                content.showText(stamp.text());
                content.endText();
            }
        } catch (IOException e) {
            throw new PdfProcessingException("Could not draw text on page " + pageNumber, e);
        }
    }

    @Override
    public void encrypt(PDDocument document, EncryptionSettings settings) {
        AccessPermission permissions = new AccessPermission();
        permissions.setCanPrint(settings.allowPrinting());
        permissions.setCanPrintFaithful(settings.allowPrinting());
        permissions.setCanExtractContent(settings.allowCopying());
        permissions.setCanExtractForAccessibility(true);
        StandardProtectionPolicy policy = new StandardProtectionPolicy(settings.ownerPassword(),
                settings.userPassword(), permissions);
        policy.setEncryptionKeyLength(AES_256);
        policy.setPreferAES(true);
        try {
            document.protect(policy);
        } catch (IOException e) {
            throw new PdfProcessingException("Could not encrypt PDF", e);
        }
    }

    @Override
    public void removeSecurity(PDDocument document) {
        document.setAllSecurityToBeRemoved(true);
    }

    @Override
    public String extractText(PDDocument document, List<PageRange> ranges) {
        StringBuilder text = new StringBuilder();
        try {
            PDFTextStripper stripper = new PDFTextStripper();
            for (PageRange range : ranges) {
                stripper.setStartPage(range.start());
                stripper.setEndPage(range.end());
                text.append(stripper.getText(document));
            }
            return text.toString();
        } catch (IOException e) {
            throw new PdfProcessingException("Could not extract text", e);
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
        Trace.step(Pattern.ADAPTER, "Translator", "PdfBoxEngine.toBytes",
                "Our code asks to 'save this PDF'. This class translates that into the PDF library's own save call.");
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new PdfProcessingException("Could not save PDF", e);
        }
    }

    private static PDType1Font font(boolean bold) {
        return bold ? BOLD : REGULAR;
    }

    private static void closeQuietly(PDDocument document) {
        try {
            document.close();
        } catch (IOException ignored) {
            // best effort: the original failure is more important
        }
    }
}
