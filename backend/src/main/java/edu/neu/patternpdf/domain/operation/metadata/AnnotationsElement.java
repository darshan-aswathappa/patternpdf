package edu.neu.patternpdf.domain.operation.metadata;

import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotation;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget;

/**
 * Pattern: Visitor - Role: ConcreteElement
 * Why: Comments, links, highlights and attachments added on top of pages. Form
 * fields (widgets) are kept: they are
 * content, not leftover annotations, and removing them would break the form.
 */
public record AnnotationsElement(PDDocument document) implements PdfElement {

    @Override
    public void accept(PdfElementVisitor visitor) {
        visitor.visit(this);
    }

    /**
     * Number of removable annotations per 1-based page, only for pages that have
     * any.
     */
    public Map<Integer, Integer> countsByPage() {
        Map<Integer, Integer> counts = new TreeMap<>();
        int number = 1;
        for (PDPage page : document.getPages()) {
            int count = removable(page).size();
            if (count > 0) {
                counts.put(number, count);
            }
            number++;
        }
        return counts;
    }

    public void removeAll() {
        try {
            for (PDPage page : document.getPages()) {
                List<PDAnnotation> kept = page.getAnnotations().stream()
                        .filter(AnnotationsElement::isKept)
                        .toList();
                page.setAnnotations(kept);
            }
        } catch (IOException e) {
            throw new PdfProcessingException("Could not remove annotations", e);
        }
    }

    private static List<PDAnnotation> removable(PDPage page) {
        try {
            return page.getAnnotations().stream().filter(a -> !isKept(a)).toList();
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read annotations", e);
        }
    }

    private static boolean isKept(PDAnnotation annotation) {
        return annotation instanceof PDAnnotationWidget;
    }
}
