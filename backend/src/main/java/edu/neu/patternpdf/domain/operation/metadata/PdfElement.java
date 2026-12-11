package edu.neu.patternpdf.domain.operation.metadata;

/**
 * Pattern: Visitor - Role: Element
 * Why: Each kind of PDF content that can carry hidden or personal data accepts
 * a visitor, which then decides what
 * to do with it (report it, strip it). The element classes never change when a
 * new analysis is added.
 */
public interface PdfElement {

    void accept(PdfElementVisitor visitor);
}
