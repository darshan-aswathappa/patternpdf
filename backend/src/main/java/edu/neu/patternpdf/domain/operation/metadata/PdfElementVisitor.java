package edu.neu.patternpdf.domain.operation.metadata;

/**
 * Pattern: Visitor - Role: Visitor
 * Why: One method per element type. {@link MetadataReportVisitor} reads the
 * elements; {@link MetadataStripVisitor}
 * removes them. A new analysis is a new visitor class, not a change to every
 * element.
 */
public interface PdfElementVisitor {

    void visit(DocumentInfoElement element);

    void visit(XmpMetadataElement element);

    void visit(AnnotationsElement element);

    void visit(EmbeddedFilesElement element);

    void visit(JavaScriptElement element);
}
