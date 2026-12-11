package edu.neu.patternpdf.domain.operation.metadata;

/**
 * Pattern: Visitor - Role: ConcreteVisitor
 * Why: Removes every element it visits, leaving the pages themselves untouched.
 */
public class MetadataStripVisitor implements PdfElementVisitor {

    @Override
    public void visit(DocumentInfoElement element) {
        element.clear();
    }

    @Override
    public void visit(XmpMetadataElement element) {
        element.remove();
    }

    @Override
    public void visit(AnnotationsElement element) {
        element.removeAll();
    }

    @Override
    public void visit(EmbeddedFilesElement element) {
        element.remove();
    }

    @Override
    public void visit(JavaScriptElement element) {
        element.remove();
    }
}
