package edu.neu.patternpdf.domain.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.TestFactories;
import edu.neu.patternpdf.support.TestPdfs;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.junit.jupiter.api.Test;

/** Phase 2 acceptance: Merge → Watermark → Compress → Encrypt yields a correct, password-protected PDF. */
class PipelineAcceptanceTest {

    private final PdfBoxEngine engine = new PdfBoxEngine();
    private final InMemoryFileStorage storage = new InMemoryFileStorage();
    private final PipelineFactory pipelines = new PipelineFactory(TestFactories.factory(engine, storage), storage);

    private InputFile pdf(String name, byte[] content) {
        return new InputFile(UUID.randomUUID(), storage.put(content), name, "application/pdf");
    }

    @Test
    void mergeWatermarkCompressEncrypt() throws IOException {
        Pipeline pipeline = pipelines.builder().from(List.of(UUID.randomUUID(), UUID.randomUUID()))
                .then("merge", Map.of())
                .then("watermark", Map.of("text", "INTERNAL", "position", "CENTER", "rotation", 0))
                .then("compress", Map.of("level", "HEAVY"))
                .then("encrypt", Map.of("userPassword", "letmein"))
                .build();
        OperationContext ctx = new OperationContext(
                List.of(pdf("a.pdf", TestPdfs.withPages(2)), pdf("b.pdf", TestPdfs.withLargeImage())),
                pipeline.options(), "client", null);
        int storedBefore = storage.size();

        OperationResult result = pipeline.operation().apply(ctx);

        assertThat(storage.size()).as("intermediate files were removed").isEqualTo(storedBefore + 1);
        byte[] output = storage.read(result.outputs().get(0).storageKey());
        assertThat(result.outputs().get(0).metadata().originalName())
                .isEqualTo("a-merge-watermark-compress-encrypt.pdf");
        assertThatThrownBy(() -> Loader.loadPDF(output)).isInstanceOf(InvalidPasswordException.class);
        try (PDDocument doc = Loader.loadPDF(output, "letmein")) {
            assertThat(doc.isEncrypted()).isTrue();
            assertThat(doc.getEncryption().getLength()).isEqualTo(256);
            assertThat(doc.getNumberOfPages()).isEqualTo(3);
            doc.setAllSecurityToBeRemoved(true);
            ByteArrayOutputStream plain = new ByteArrayOutputStream();
            doc.save(plain);
            String text = TestPdfs.textOf(plain.toByteArray());
            assertThat(text).contains("Page 1").contains("Page 2");
            assertThat(text.split("INTERNAL", -1).length - 1).as("watermark on every page").isEqualTo(3);
        }
    }
}
