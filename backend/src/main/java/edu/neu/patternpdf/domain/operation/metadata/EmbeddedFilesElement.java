package edu.neu.patternpdf.domain.operation.metadata;

import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.PDEmbeddedFilesNameTreeNode;

/**
 * Pattern: Visitor - Role: ConcreteElement
 * Why: Files attached to the document itself (the "embedded files" name tree).
 */
public record EmbeddedFilesElement(PDDocument document) implements PdfElement {

    @Override
    public void accept(PdfElementVisitor visitor) {
        visitor.visit(this);
    }

    public List<String> names() {
        PDDocumentNameDictionary names = document.getDocumentCatalog().getNames();
        PDEmbeddedFilesNameTreeNode tree = names == null ? null : names.getEmbeddedFiles();
        List<String> found = new ArrayList<>();
        if (tree != null) {
            collect(tree, found);
        }
        return found;
    }

    public void remove() {
        PDDocumentNameDictionary names = document.getDocumentCatalog().getNames();
        if (names != null) {
            names.setEmbeddedFiles(null);
        }
    }

    private static void collect(PDEmbeddedFilesNameTreeNode node, List<String> found) {
        try {
            if (node.getNames() != null) {
                found.addAll(node.getNames().keySet());
            }
            if (node.getKids() != null) {
                for (var kid : node.getKids()) {
                    collect((PDEmbeddedFilesNameTreeNode) kid, found);
                }
            }
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read embedded files", e);
        }
    }
}
