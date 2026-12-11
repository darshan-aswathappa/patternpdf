package edu.neu.patternpdf.domain.operation.metadata;

import static org.assertj.core.api.Assertions.assertThat;

import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.ScanMetadataOperation;
import edu.neu.patternpdf.domain.operation.StripMetadataOperation;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.MetadataPdfs;
import edu.neu.patternpdf.support.TestPdfs;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;

/** The report and strip visitors over the same elements. */
class MetadataVisitorsTest {

    private final PdfBoxEngine engine = new PdfBoxEngine();
    private final InMemoryFileStorage storage = new InMemoryFileStorage();

    private byte[] run(PdfOperation op, byte[] pdf) {
        InputFile input = new InputFile(UUID.randomUUID(), storage.put(pdf), "report.pdf", "application/pdf");
        OperationResult result = op.apply(new OperationContext(List.of(input), new MergeOptions(), "client", null));
        assertThat(result.outputs()).hasSize(1);
        return storage.read(result.outputs().get(0).storageKey());
    }

    private String report(byte[] pdf) {
        return new String(run(new ScanMetadataOperation(engine, storage), pdf), StandardCharsets.UTF_8);
    }

    @Test
    void reportListsEveryKindOfHiddenData() {
        String report = report(MetadataPdfs.fullyLoaded());
        assertThat(report)
                .contains("Author: Ada Lovelace")
                .contains("Creator: Writer 9")
                .contains("Department: Finance")
                .contains("XMP metadata: present")
                .contains("Annotations: 1 on 1 page(s)")
                .contains("Page 1: 1")
                .contains("secret.txt")
                .contains("document script 'init'")
                .contains("open action")
                .contains("item(s) that Strip Metadata would remove");
    }

    @Test
    void reportOnACleanFileFindsNothing() {
        assertThat(report(TestPdfs.withPages(1)))
                .contains("XMP metadata: none")
                .contains("Annotations: none")
                .contains("Embedded files: none")
                .contains("JavaScript: none")
                .contains("nothing that Strip Metadata would remove");
    }

    @Test
    void stripRemovesEverythingAndKeepsThePages() throws IOException {
        byte[] clean = run(new StripMetadataOperation(engine, storage), MetadataPdfs.fullyLoaded());
        assertThat(TestPdfs.pageCount(clean)).isEqualTo(2);
        assertThat(TestPdfs.textOfPage(clean, 2)).contains("Page 2");
        try (PDDocument doc = Loader.loadPDF(clean)) {
            assertThat(new DocumentInfoElement(doc).fields()).isEmpty();
            assertThat(new XmpMetadataElement(doc).isPresent()).isFalse();
            assertThat(new AnnotationsElement(doc).countsByPage()).isEmpty();
            assertThat(new EmbeddedFilesElement(doc).names()).isEmpty();
            assertThat(new JavaScriptElement(doc).locations()).isEmpty();
        }
        assertThat(report(clean)).contains("nothing that Strip Metadata would remove");
    }

    @Test
    void visitorsAreInterchangeableOverTheSameElements() throws IOException {
        try (PDDocument doc = Loader.loadPDF(MetadataPdfs.fullyLoaded())) {
            MetadataReportVisitor reader = new MetadataReportVisitor();
            PdfElements.accept(doc, reader);
            assertThat(reader.findings()).isPositive();
            PdfElements.accept(doc, new MetadataStripVisitor());
            MetadataReportVisitor after = new MetadataReportVisitor();
            PdfElements.accept(doc, after);
            assertThat(after.findings()).isZero();
        }
    }

    @Test
    void bothToolsNeedExactlyOneFile() {
        InputFile a = new InputFile(UUID.randomUUID(), storage.put(TestPdfs.withPages(1)), "a.pdf", "application/pdf");
        InputFile b = new InputFile(UUID.randomUUID(), storage.put(TestPdfs.withPages(1)), "b.pdf", "application/pdf");
        OperationContext two = new OperationContext(List.of(a, b), new MergeOptions(), "client", null);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new StripMetadataOperation(engine, storage).apply(two))
                .isInstanceOf(OperationException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new ScanMetadataOperation(engine, storage).apply(two))
                .isInstanceOf(OperationException.class);
    }
}
