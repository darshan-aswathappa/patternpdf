package edu.neu.patternpdf.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.options.EncryptOptions;
import edu.neu.patternpdf.domain.operation.options.ExtractTextOptions;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.domain.operation.options.RemovePasswordOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.TestPdfs;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.junit.jupiter.api.Test;

/** Encrypt, Remove Password and Extract Text end-to-end against real PDFBox. */
class ProtectionOperationsTest {

    private final PdfEngine engine = new PdfBoxEngine();
    private final InMemoryFileStorage storage = new InMemoryFileStorage();

    private OperationContext ctx(byte[] pdf) {
        InputFile input = new InputFile(UUID.randomUUID(), storage.put(pdf), "report.pdf", "application/pdf");
        return new OperationContext(List.of(input), new MergeOptions(), "client", null);
    }

    private OperationResult run(PdfOperation op, byte[] pdf) {
        OperationResult result = op.apply(ctx(pdf));
        assertThat(result.outputs()).hasSize(1);
        return result;
    }

    private byte[] bytes(OperationResult result) {
        return storage.read(result.outputs().get(0).storageKey());
    }

    private byte[] encrypt(byte[] pdf, String user, boolean print, boolean copy) {
        return bytes(run(new EncryptOperation(engine, storage, new EncryptOptions(user, "owner-secret", print, copy)),
                pdf));
    }

    @Test
    void encryptUsesAes256AndNeedsThePassword() throws IOException {
        byte[] locked = encrypt(TestPdfs.withPages(2), "open-sesame", true, false);
        assertThatThrownBy(() -> Loader.loadPDF(locked)).isInstanceOf(InvalidPasswordException.class);
        try (PDDocument doc = Loader.loadPDF(locked, "open-sesame")) {
            assertThat(doc.isEncrypted()).isTrue();
            assertThat(doc.getEncryption().getLength()).isEqualTo(256);
            assertThat(doc.getNumberOfPages()).isEqualTo(2);
            assertThat(doc.getCurrentAccessPermission().canPrint()).isTrue();
            assertThat(doc.getCurrentAccessPermission().canExtractContent()).isFalse();
        }
    }

    @Test
    void encryptGeneratesAnOwnerPasswordWhenNoneIsGiven() throws IOException {
        EncryptOptions options = new EncryptOptions("user", " ", false, true);
        byte[] locked = bytes(run(new EncryptOperation(engine, storage, options), TestPdfs.withPages(1)));
        try (PDDocument doc = Loader.loadPDF(locked, "user")) {
            assertThat(doc.getCurrentAccessPermission().canPrint()).isFalse();
            assertThat(doc.getCurrentAccessPermission().canExtractContent()).isTrue();
        }
    }

    @Test
    void removePasswordProducesAnUnprotectedCopy() throws IOException {
        byte[] locked = encrypt(TestPdfs.withPages(3), "pw", true, true);
        OperationResult result = run(new RemovePasswordOperation(engine, storage, new RemovePasswordOptions("pw")),
                locked);
        try (PDDocument doc = Loader.loadPDF(bytes(result))) {
            assertThat(doc.isEncrypted()).isFalse();
            assertThat(doc.getNumberOfPages()).isEqualTo(3);
        }
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("report-remove-password.pdf");
    }

    @Test
    void removePasswordFailsClearlyOnAWrongPassword() {
        byte[] locked = encrypt(TestPdfs.withPages(1), "right", true, true);
        RemovePasswordOperation op = new RemovePasswordOperation(engine, storage, new RemovePasswordOptions("wrong"));
        assertThatThrownBy(() -> op.apply(ctx(locked)))
                .isInstanceOf(PdfProcessingException.class).hasMessage("The password is incorrect");
    }

    @Test
    void removePasswordAlsoAcceptsUnprotectedFiles() {
        RemovePasswordOperation op = new RemovePasswordOperation(engine, storage, new RemovePasswordOptions(null));
        assertThat(TestPdfs.pageCount(bytes(run(op, TestPdfs.withPages(1))))).isEqualTo(1);
    }

    @Test
    void extractTextWritesEveryPageToATextFile() {
        OperationResult result = run(new ExtractTextOperation(engine, storage, new ExtractTextOptions("")),
                TestPdfs.withPages(3));
        String text = new String(bytes(result), StandardCharsets.UTF_8);
        assertThat(text).contains("Page 1").contains("Page 2").contains("Page 3");
        assertThat(result.outputs().get(0).metadata().contentType()).isEqualTo("text/plain");
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("report-text.txt");
        assertThat(result.outputs().get(0).metadata().pageCount()).isNull();
    }

    @Test
    void extractTextHonoursThePageSelection() {
        OperationResult result = run(new ExtractTextOperation(engine, storage, new ExtractTextOptions("3,1")),
                TestPdfs.withPages(4));
        String text = new String(bytes(result), StandardCharsets.UTF_8);
        assertThat(text).contains("Page 3").contains("Page 1").doesNotContain("Page 2").doesNotContain("Page 4");
        assertThat(text.indexOf("Page 3")).as("ranges keep the requested order").isLessThan(text.indexOf("Page 1"));
    }

    @Test
    void optionsNeverPrintPasswords() {
        assertThat(new EncryptOptions("user-secret", "owner-secret", true, false).toString())
                .doesNotContain("user-secret").doesNotContain("owner-secret");
        assertThat(new RemovePasswordOptions("pw-secret").toString()).doesNotContain("pw-secret");
    }
}
