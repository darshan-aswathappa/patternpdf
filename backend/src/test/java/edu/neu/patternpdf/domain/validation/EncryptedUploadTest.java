package edu.neu.patternpdf.domain.validation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.infrastructure.config.PatternPdfProperties;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.support.TestPdfs;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Encrypted PDFs pass the chain only when the upload is meant for the Remove Password tool. */
class EncryptedUploadTest {

    private final PdfEngine engine = new PdfBoxEngine();
    private final UploadValidator chain = new ValidationConfig().uploadValidationChain(engine,
            new PatternPdfProperties(
                    new PatternPdfProperties.Storage("local", "/tmp"),
                    new PatternPdfProperties.Files(Duration.ofHours(1)),
                    new PatternPdfProperties.Upload(10_000_000, 100),
                    new PatternPdfProperties.Executor(1, 1, 1)));

    @Test
    void encryptedPdfIsRejectedByDefault() {
        UploadCandidate candidate = new UploadCandidate("locked.pdf", "application/pdf", TestPdfs.encrypted());
        assertThatThrownBy(() -> chain.validate(candidate))
                .isInstanceOf(UploadRejectedException.class).hasMessageContaining("password protected");
    }

    @Test
    void encryptedPdfPassesTheWholeChainWhenAllowed() {
        UploadCandidate candidate = new UploadCandidate("locked.pdf", "application/pdf", TestPdfs.encrypted(), true);
        assertThatCode(() -> chain.validate(candidate)).doesNotThrowAnyException();
    }

    @Test
    void allowingEncryptionDoesNotLetCorruptFilesThrough() {
        UploadCandidate candidate = new UploadCandidate("bad.pdf", "application/pdf", TestPdfs.corrupted(), true);
        assertThatThrownBy(() -> chain.validate(candidate))
                .isInstanceOf(UploadRejectedException.class).hasMessageContaining("damaged");
    }
}
