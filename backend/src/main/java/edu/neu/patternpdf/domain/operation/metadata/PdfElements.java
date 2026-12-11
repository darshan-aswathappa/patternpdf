package edu.neu.patternpdf.domain.operation.metadata;

import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;

/** The Visitor's object structure: the elements of one document that a visitor walks over. */
public final class PdfElements {

    private PdfElements() {
    }

    public static List<PdfElement> of(PDDocument document) {
        return List.of(
                new DocumentInfoElement(document),
                new XmpMetadataElement(document),
                new AnnotationsElement(document),
                new EmbeddedFilesElement(document),
                new JavaScriptElement(document));
    }

    public static void accept(PDDocument document, PdfElementVisitor visitor) {
        of(document).forEach(element -> element.accept(visitor));
    }
}
