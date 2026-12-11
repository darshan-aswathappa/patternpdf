package edu.neu.patternpdf.domain.operation.metadata;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;

/**
 * Pattern: Visitor - Role: ConcreteElement
 * Why: The classic "document properties" dictionary (title, author, creator,
 * dates and custom keys).
 */
public record DocumentInfoElement(PDDocument document) implements PdfElement {

    private static final Set<String> STANDARD_KEYS = Set.of("Title", "Author", "Subject",
            "Keywords", "Creator", "Producer", "CreationDate", "ModDate", "Trapped");

    @Override
    public void accept(PdfElementVisitor visitor) {
        visitor.visit(this);
    }

    /** The properties that have a value, in a stable order. */
    public Map<String, String> fields() {
        PDDocumentInformation info = document.getDocumentInformation();
        Map<String, String> fields = new LinkedHashMap<>();
        put(fields, "Title", info.getTitle());
        put(fields, "Author", info.getAuthor());
        put(fields, "Subject", info.getSubject());
        put(fields, "Keywords", info.getKeywords());
        put(fields, "Creator", info.getCreator());
        put(fields, "Producer", info.getProducer());
        put(fields, "Created", info.getCreationDate() == null ? null : info.getCreationDate().toInstant().toString());
        put(fields, "Modified",
                info.getModificationDate() == null ? null : info.getModificationDate().toInstant().toString());
        info.getMetadataKeys().stream()
                .filter(key -> !STANDARD_KEYS.contains(key))
                .sorted()
                .forEach(key -> put(fields, key, info.getCustomMetadataValue(key)));
        return fields;
    }

    public void clear() {
        document.setDocumentInformation(new PDDocumentInformation());
    }

    private static void put(Map<String, String> fields, String name, String value) {
        if (value != null && !value.isBlank()) {
            fields.put(name, value);
        }
    }
}
