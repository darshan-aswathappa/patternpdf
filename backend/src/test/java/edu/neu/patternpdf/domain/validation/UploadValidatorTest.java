package edu.neu.patternpdf.domain.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.support.TestPdfs;
import java.util.Arrays;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UploadValidatorTest {

    private final PdfEngine engine = spy(new PdfBoxEngine());

    private static UploadCandidate candidate(String name, byte[] content) {
        return new UploadCandidate(name, "application/octet-stream", content);
    }

    @Nested
    class FileType {
        private final UploadValidator validator = new FileTypeValidator();

        @Test
        void acceptsPdfPngAndJpegByContent() {
            assertThatCode(() -> validator.validate(candidate("a.pdf", TestPdfs.withPages(1)))).doesNotThrowAnyException();
            assertThatCode(() -> validator.validate(candidate("b.bin", TestPdfs.png(4, 4)))).doesNotThrowAnyException();
            assertThatCode(() -> validator.validate(candidate("c", TestPdfs.jpg(4, 4)))).doesNotThrowAnyException();
        }

        @Test
        void rejectsOtherContentEvenWithPdfExtension() {
            assertThatThrownBy(() -> validator.validate(candidate("evil.pdf", "hello world".getBytes())))
                    .isInstanceOfSatisfying(UploadRejectedException.class, e -> {
                        assertThat(e.validator()).isEqualTo("file-type");
                        assertThat(e.getMessage()).contains("evil.pdf").contains("Only PDF, JPG and PNG");
                    });
        }
    }

    @Nested
    class FileSize {
        private final UploadValidator validator = new FileSizeValidator(1024 * 1024);

        @Test
        void rejectsEmptyFiles() {
            assertThatThrownBy(() -> validator.validate(candidate("e.pdf", new byte[0])))
                    .isInstanceOf(UploadRejectedException.class).hasMessageContaining("empty");
        }

        @Test
        void rejectsFilesOverTheLimit() {
            byte[] big = new byte[1024 * 1024 + 1];
            Arrays.fill(big, (byte) 'x');
            assertThatThrownBy(() -> validator.validate(candidate("big.pdf", big)))
                    .isInstanceOfSatisfying(UploadRejectedException.class, e -> {
                        assertThat(e.validator()).isEqualTo("file-size");
                        assertThat(e.getMessage()).contains("1 MB limit");
                    });
        }

        @Test
        void acceptsFilesAtTheLimit() {
            assertThatCode(() -> validator.validate(candidate("ok.pdf", new byte[1024 * 1024]))).doesNotThrowAnyException();
        }
    }

    @Nested
    class Encryption {
        private final UploadValidator validator = new EncryptionValidator(engine);

        @Test
        void rejectsPasswordProtectedPdf() {
            assertThatThrownBy(() -> validator.validate(candidate("locked.pdf", TestPdfs.encrypted())))
                    .isInstanceOfSatisfying(UploadRejectedException.class, e -> {
                        assertThat(e.validator()).isEqualTo("encryption");
                        assertThat(e.getMessage()).contains("password protected");
                    });
        }

        @Test
        void acceptsPlainPdfAndIgnoresImages() {
            assertThatCode(() -> validator.validate(candidate("a.pdf", TestPdfs.withPages(1)))).doesNotThrowAnyException();
            assertThatCode(() -> validator.validate(candidate("a.png", TestPdfs.png(4, 4)))).doesNotThrowAnyException();
        }
    }

    @Nested
    class Corruption {
        private final UploadValidator validator = new CorruptionValidator(engine);

        @Test
        void rejectsDamagedPdf() {
            assertThatThrownBy(() -> validator.validate(candidate("broken.pdf", TestPdfs.corrupted())))
                    .isInstanceOfSatisfying(UploadRejectedException.class, e -> {
                        assertThat(e.validator()).isEqualTo("corruption");
                        assertThat(e.getMessage()).contains("damaged");
                    });
        }

        @Test
        void rejectsDamagedImage() {
            byte[] truncatedPng = Arrays.copyOf(TestPdfs.png(10, 10), 12);
            assertThatThrownBy(() -> validator.validate(candidate("broken.png", truncatedPng)))
                    .isInstanceOf(UploadRejectedException.class).hasMessageContaining("image is damaged");
        }

        @Test
        void acceptsValidFiles() {
            assertThatCode(() -> validator.validate(candidate("a.pdf", TestPdfs.withPages(2)))).doesNotThrowAnyException();
            assertThatCode(() -> validator.validate(candidate("a.jpg", TestPdfs.jpg(8, 8)))).doesNotThrowAnyException();
        }
    }

    @Nested
    class PageCount {
        private final UploadValidator validator = new PageCountValidator(engine, 3);

        @Test
        void rejectsTooManyPages() {
            assertThatThrownBy(() -> validator.validate(candidate("long.pdf", TestPdfs.withPages(4))))
                    .isInstanceOfSatisfying(UploadRejectedException.class, e -> {
                        assertThat(e.validator()).isEqualTo("page-count");
                        assertThat(e.getMessage()).contains("4 pages; the limit is 3");
                    });
        }

        @Test
        void rejectsEmptyDocument() {
            assertThatThrownBy(() -> validator.validate(candidate("none.pdf", TestPdfs.withPages(0))))
                    .isInstanceOf(UploadRejectedException.class).hasMessageContaining("no pages");
        }

        @Test
        void acceptsWithinLimitAndSkipsImages() {
            assertThatCode(() -> validator.validate(candidate("ok.pdf", TestPdfs.withPages(3)))).doesNotThrowAnyException();
            assertThatCode(() -> validator.validate(candidate("ok.png", TestPdfs.png(4, 4)))).doesNotThrowAnyException();
        }
    }

    @Nested
    class Chain {
        private UploadValidator chain() {
            UploadValidator head = new FileSizeValidator(10 * 1024 * 1024);
            head.linkWith(new FileTypeValidator())
                    .linkWith(new EncryptionValidator(engine))
                    .linkWith(new CorruptionValidator(engine))
                    .linkWith(new PageCountValidator(engine, 100));
            return head;
        }

        @Test
        void validFileTraversesWholeChainParsingPdfOnce() {
            UploadCandidate pdf = candidate("ok.pdf", TestPdfs.withPages(2));
            chain().validate(pdf);
            verify(engine, times(1)).inspect(pdf.content());
        }

        @Test
        void stopsAtFirstFailingHandler() {
            assertThatThrownBy(() -> chain().validate(candidate("x.txt", "plain text".getBytes())))
                    .isInstanceOfSatisfying(UploadRejectedException.class,
                            e -> assertThat(e.validator()).isEqualTo("file-type"));
            verify(engine, never()).inspect(org.mockito.ArgumentMatchers.any());
        }

        @Test
        void eachFailureIsReportedByTheRightHandler() {
            assertRejectedBy(TestPdfs.encrypted(), "encryption");
            assertRejectedBy(TestPdfs.corrupted(), "corruption");
        }

        private void assertRejectedBy(byte[] content, String validator) {
            assertThatThrownBy(() -> chain().validate(candidate("f.pdf", content)))
                    .isInstanceOfSatisfying(UploadRejectedException.class,
                            e -> assertThat(e.validator()).isEqualTo(validator));
        }
    }
}
