package edu.neu.patternpdf.infrastructure.pdf;

import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/** PDFBox-specific helper used by {@link PdfBoxEngine}: places one image per page, scaled to fit. */
final class ImagePageWriter {

    private static final float MARGIN = 24f;

    private final PDDocument document;
    private final PageSize pageSize;

    ImagePageWriter(PDDocument document, PageSize pageSize) {
        this.document = document;
        this.pageSize = pageSize;
    }

    void addPage(byte[] imageBytes, String name) throws IOException {
        PDImageXObject image = PDImageXObject.createFromByteArray(document, imageBytes, name);
        float imageWidth = image.getWidth();
        float imageHeight = image.getHeight();
        PDRectangle box = pageBox(imageWidth, imageHeight);
        PDPage page = new PDPage(box);
        document.addPage(page);

        float margin = pageSize == PageSize.FIT ? 0f : MARGIN;
        float availableWidth = box.getWidth() - 2 * margin;
        float availableHeight = box.getHeight() - 2 * margin;
        float scale = Math.min(availableWidth / imageWidth, availableHeight / imageHeight);
        float drawWidth = imageWidth * scale;
        float drawHeight = imageHeight * scale;
        float x = (box.getWidth() - drawWidth) / 2;
        float y = (box.getHeight() - drawHeight) / 2;

        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            content.drawImage(image, x, y, drawWidth, drawHeight);
        }
    }

    private PDRectangle pageBox(float imageWidth, float imageHeight) {
        PDRectangle base = switch (pageSize) {
            case A4 -> PDRectangle.A4;
            case LETTER -> PDRectangle.LETTER;
            case FIT -> new PDRectangle(imageWidth, imageHeight);
        };
        boolean landscapeImage = imageWidth > imageHeight;
        boolean portraitPage = base.getWidth() < base.getHeight();
        if (pageSize != PageSize.FIT && landscapeImage && portraitPage) {
            return new PDRectangle(base.getHeight(), base.getWidth());
        }
        return base;
    }
}
