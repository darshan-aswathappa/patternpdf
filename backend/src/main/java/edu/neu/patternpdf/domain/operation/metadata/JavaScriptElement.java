package edu.neu.patternpdf.domain.operation.metadata;

import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.PDJavascriptNameTreeNode;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionJavaScript;
import org.apache.pdfbox.pdmodel.interactive.action.PDDocumentCatalogAdditionalActions;

/**
 * Pattern: Visitor - Role: ConcreteElement
 * Why: Scripts that run when the file is opened: named document scripts and the
 * open action.
 */
public record JavaScriptElement(PDDocument document) implements PdfElement {

    @Override
    public void accept(PdfElementVisitor visitor) {
        visitor.visit(this);
    }

    /** Where scripts were found, e.g. "document script 'init'" or "open action". */
    public List<String> locations() {
        List<String> found = new ArrayList<>();
        PDDocumentNameDictionary names = document.getDocumentCatalog().getNames();
        PDJavascriptNameTreeNode tree = names == null ? null : names.getJavaScript();
        if (tree != null) {
            collect(tree, found);
        }
        if (hasScriptOpenAction()) {
            found.add("open action");
        }
        return found;
    }

    public void remove() {
        PDDocumentNameDictionary names = document.getDocumentCatalog().getNames();
        if (names != null) {
            names.setJavascript(null);
        }
        if (hasScriptOpenAction()) {
            document.getDocumentCatalog().setOpenAction(null);
        }
        document.getDocumentCatalog().setActions(new PDDocumentCatalogAdditionalActions());
    }

    private boolean hasScriptOpenAction() {
        try {
            return document.getDocumentCatalog().getOpenAction() instanceof PDActionJavaScript;
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read the open action", e);
        }
    }

    private static void collect(PDJavascriptNameTreeNode node, List<String> found) {
        try {
            if (node.getNames() != null) {
                node.getNames().keySet().forEach(name -> found.add("document script '" + name + "'"));
            }
            if (node.getKids() != null) {
                for (var kid : node.getKids()) {
                    collect((PDJavascriptNameTreeNode) kid, found);
                }
            }
        } catch (IOException e) {
            throw new PdfProcessingException("Could not read document scripts", e);
        }
    }
}
