package edu.neu.patternpdf.domain.operation.metadata;

import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDMetadata;

/**
 * Pattern: Visitor - Role: ConcreteElement
 * Why: The XMP packet in the document catalog, which often repeats (and
 * extends) the properties dictionary.
 */
public record XmpMetadataElement(PDDocument document) implements PdfElement {

    @Override
    public void accept(PdfElementVisitor visitor) {
        visitor.visit(this);
    }

    public boolean isPresent() {
        return document.getDocumentCatalog().getMetadata() != null;
    }

    /** Size of the XMP packet in bytes, or 0 when there is none. */
    public int sizeBytes() {
        PDMetadata metadata = document.getDocumentCatalog().getMetadata();
        if (metadata == null) {
            return 0;
        }
        try {
            return metadata.toByteArray().length;
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read XMP metadata", e);
        }
    }

    public void remove() {
        document.getDocumentCatalog().setMetadata(null);
    }
}
