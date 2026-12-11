package edu.neu.patternpdf.support;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentCatalog;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.PDEmbeddedFilesNameTreeNode;
import org.apache.pdfbox.pdmodel.PDJavascriptNameTreeNode;
import org.apache.pdfbox.pdmodel.common.PDMetadata;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.apache.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionJavaScript;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationText;

/** Builds PDFs that carry every kind of hidden data the privacy tools look for. */
public final class MetadataPdfs {

    private MetadataPdfs() {
    }

    /** Two pages with properties, XMP, one comment on page 1, an attachment and two scripts. */
    public static byte[] fullyLoaded() {
        try (PDDocument doc = Loader.loadPDF(TestPdfs.withPages(2))) {
            PDDocumentInformation info = new PDDocumentInformation();
            info.setTitle("Quarterly plan");
            info.setAuthor("Ada Lovelace");
            info.setCreator("Writer 9");
            info.setProducer("Acme PDF");
            info.setCreationDate(Calendar.getInstance());
            info.setCustomMetadataValue("Department", "Finance");
            doc.setDocumentInformation(info);

            PDDocumentCatalog catalog = doc.getDocumentCatalog();
            catalog.setMetadata(new PDMetadata(doc,
                    new ByteArrayInputStream("<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"/>".getBytes(StandardCharsets.UTF_8))));

            PDAnnotationText note = new PDAnnotationText();
            note.setContents("check this figure");
            doc.getPage(0).setAnnotations(List.of(note));

            PDDocumentNameDictionary names = new PDDocumentNameDictionary(catalog);
            PDComplexFileSpecification spec = new PDComplexFileSpecification();
            spec.setFile("secret.txt");
            PDEmbeddedFile file = new PDEmbeddedFile(doc, new ByteArrayInputStream("hidden".getBytes(StandardCharsets.UTF_8)));
            spec.setEmbeddedFile(file);
            PDEmbeddedFilesNameTreeNode files = new PDEmbeddedFilesNameTreeNode();
            files.setNames(Map.of("secret.txt", spec));
            names.setEmbeddedFiles(files);

            PDJavascriptNameTreeNode scripts = new PDJavascriptNameTreeNode();
            scripts.setNames(Map.of("init", new PDActionJavaScript("app.alert('hi');")));
            names.setJavascript(scripts);
            catalog.setNames(names);
            catalog.setOpenAction(new PDActionJavaScript("app.alert('open');"));
            return TestPdfs.save(doc);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
