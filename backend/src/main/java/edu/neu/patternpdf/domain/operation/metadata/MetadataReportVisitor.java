package edu.neu.patternpdf.domain.operation.metadata;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Pattern: Visitor - Role: ConcreteVisitor
 * Why: Reads every element and writes a human-readable report; it never changes
 * the document.
 */
public class MetadataReportVisitor implements PdfElementVisitor {

    private final List<String> lines = new ArrayList<>();
    private int findings;

    @Override
    public void visit(DocumentInfoElement element) {
        Map<String, String> fields = element.fields();
        lines.add("Document properties: " + (fields.isEmpty() ? "none" : fields.size() + " set"));
        fields.forEach((name, value) -> lines.add("  " + name + ": " + value));
        findings += fields.size();
    }

    @Override
    public void visit(XmpMetadataElement element) {
        if (element.isPresent()) {
            lines.add("XMP metadata: present (" + element.sizeBytes() + " bytes)");
            findings++;
        } else {
            lines.add("XMP metadata: none");
        }
    }

    @Override
    public void visit(AnnotationsElement element) {
        Map<Integer, Integer> counts = element.countsByPage();
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            lines.add("Annotations: none");
            return;
        }
        lines.add("Annotations: " + total + " on " + counts.size() + " page(s)");
        counts.forEach((page, count) -> lines.add("  Page " + page + ": " + count));
        findings += total;
    }

    @Override
    public void visit(EmbeddedFilesElement element) {
        List<String> names = element.names();
        if (names.isEmpty()) {
            lines.add("Embedded files: none");
            return;
        }
        lines.add("Embedded files: " + names.size());
        names.forEach(name -> lines.add("  " + name));
        findings += names.size();
    }

    @Override
    public void visit(JavaScriptElement element) {
        List<String> locations = element.locations();
        if (locations.isEmpty()) {
            lines.add("JavaScript: none");
            return;
        }
        lines.add("JavaScript: " + locations.size() + " found");
        locations.forEach(location -> lines.add("  " + location));
        findings += locations.size();
    }

    public int findings() {
        return findings;
    }

    /** The full report, ending with a one-line summary. */
    public String report(String title) {
        String summary = findings == 0
                ? "Summary: nothing that Strip Metadata would remove."
                : "Summary: " + findings + " item(s) that Strip Metadata would remove.";
        return Stream.concat(Stream.of("Privacy report for " + title, ""), Stream.concat(lines.stream(),
                Stream.of("", summary))).collect(Collectors.joining(System.lineSeparator())) + System.lineSeparator();
    }
}
