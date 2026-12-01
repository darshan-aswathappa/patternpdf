package edu.neu.patternpdf.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.domain.operation.strategy.EveryPageSplit;
import edu.neu.patternpdf.domain.operation.strategy.FixedSizeSplit;
import edu.neu.patternpdf.domain.operation.strategy.HeavyCompression;
import edu.neu.patternpdf.domain.operation.strategy.JpgFormat;
import edu.neu.patternpdf.domain.operation.strategy.PngFormat;
import edu.neu.patternpdf.domain.operation.strategy.RangeSplit;
import edu.neu.patternpdf.infrastructure.pdf.PageSize;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.TestPdfs;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;

/** Runs every concrete operation end-to-end against real PDFBox and in-memory storage. */
class OperationsTest {

    private final PdfEngine engine = new PdfBoxEngine();
    private final InMemoryFileStorage storage = new InMemoryFileStorage();
    private final List<Integer> progress = new ArrayList<>();

    private InputFile input(String name, String type, byte[] content) {
        return new InputFile(UUID.randomUUID(), storage.put(content), name, type);
    }

    private InputFile pdf(String name, int pages) {
        return input(name, "application/pdf", TestPdfs.withPages(pages));
    }

    private OperationContext ctx(InputFile... inputs) {
        return new OperationContext(List.of(inputs), new MergeOptions(), "client", progress::add);
    }

    private byte[] single(OperationResult result) {
        assertThat(result.outputs()).hasSize(1);
        return storage.read(result.outputs().get(0).storageKey());
    }

    @Test
    void mergeConcatenatesInOrder() {
        OperationResult result = new MergeOperation(engine, storage).apply(ctx(pdf("a.pdf", 2), pdf("b.pdf", 3)));
        byte[] merged = single(result);
        assertThat(TestPdfs.pageCount(merged)).isEqualTo(5);
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("a-merge.pdf");
        assertThat(result.outputs().get(0).metadata().pageCount()).isEqualTo(5);
        assertThat(result.outputs().get(0).metadata().sha256()).hasSize(64);
        assertThat(progress).isNotEmpty().isSorted();
    }

    @Test
    void mergeNeedsTwoFiles() {
        assertThatThrownBy(() -> new MergeOperation(engine, storage).apply(ctx(pdf("a.pdf", 1))))
                .isInstanceOf(OperationException.class).hasMessageContaining("at least two");
    }

    @Test
    void operationsRejectNonPdfInputs() {
        InputFile image = input("p.png", "image/png", TestPdfs.png(4, 4));
        assertThatThrownBy(() -> new CompressOperation(engine, storage, new HeavyCompression()).apply(ctx(image)))
                .isInstanceOf(OperationException.class).hasMessageContaining("only accepts PDF");
    }

    @Test
    void splitEveryPageProducesZipOfSinglePages() throws IOException {
        OperationResult result = new SplitOperation(engine, storage, new EveryPageSplit()).apply(ctx(pdf("doc.pdf", 3)));
        assertThat(result.outputs().get(0).metadata().contentType()).isEqualTo(ZipPackager.CONTENT_TYPE);
        List<byte[]> parts = unzip(single(result));
        assertThat(parts).hasSize(3).allSatisfy(p -> assertThat(TestPdfs.pageCount(p)).isEqualTo(1));
    }

    @Test
    void splitByRangesAndFixedSize() throws IOException {
        OperationResult ranges = new SplitOperation(engine, storage, new RangeSplit("1-2,4")).apply(ctx(pdf("d.pdf", 4)));
        assertThat(unzip(single(ranges))).extracting(TestPdfs::pageCount).containsExactly(2, 1);
        OperationResult fixed = new SplitOperation(engine, storage, new FixedSizeSplit(3)).apply(ctx(pdf("d.pdf", 7)));
        assertThat(unzip(single(fixed))).extracting(TestPdfs::pageCount).containsExactly(3, 3, 1);
    }

    @Test
    void splitIntoOnePartReturnsPlainPdf() {
        OperationResult result = new SplitOperation(engine, storage, new RangeSplit("1-2")).apply(ctx(pdf("d.pdf", 3)));
        assertThat(result.outputs().get(0).metadata().contentType()).isEqualTo("application/pdf");
        assertThat(TestPdfs.pageCount(single(result))).isEqualTo(2);
    }

    @Test
    void splitWithOutOfRangeSpecFailsClearly() {
        assertThatThrownBy(() -> new SplitOperation(engine, storage, new RangeSplit("5")).apply(ctx(pdf("d.pdf", 2))))
                .isInstanceOf(OperationException.class).hasMessageContaining("exceeds");
    }

    @Test
    void rotateSelectedPagesOnly() {
        RotateOperation rotate = new RotateOperation(engine, storage, new RotateOptions(90, "2"));
        byte[] out = single(rotate.apply(ctx(pdf("r.pdf", 3))));
        assertThat(TestPdfs.rotationOf(out, 1)).isZero();
        assertThat(TestPdfs.rotationOf(out, 2)).isEqualTo(90);
        assertThat(TestPdfs.rotationOf(out, 3)).isZero();
    }

    @Test
    void rotateAllPages() {
        byte[] out = single(new RotateOperation(engine, storage, new RotateOptions(270, "")).apply(ctx(pdf("r.pdf", 2))));
        assertThat(TestPdfs.rotationOf(out, 1)).isEqualTo(270);
        assertThat(TestPdfs.rotationOf(out, 2)).isEqualTo(270);
    }

    @Test
    void compressShrinksImageHeavyPdf() {
        byte[] original = TestPdfs.withLargeImage();
        InputFile in = input("photo.pdf", "application/pdf", original);
        byte[] out = single(new CompressOperation(engine, storage, new HeavyCompression()).apply(ctx(in)));
        assertThat(out.length).isLessThan(original.length / 2);
        assertThat(TestPdfs.pageCount(out)).isEqualTo(1);
    }

    @Test
    void pdfToImagesZipsOneImagePerPage() throws IOException {
        OperationResult result = new PdfToImagesOperation(engine, storage, new PngFormat(), 72).apply(ctx(pdf("p.pdf", 2)));
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("p-png.zip");
        List<byte[]> images = unzip(single(result));
        assertThat(images).hasSize(2).allSatisfy(img -> assertThat(new String(img, 1, 3)).isEqualTo("PNG"));
    }

    @Test
    void pdfToImagesSinglePageReturnsTheImageDirectly() {
        OperationResult result = new PdfToImagesOperation(engine, storage, new JpgFormat(), 72).apply(ctx(pdf("p.pdf", 1)));
        assertThat(result.outputs().get(0).metadata().contentType()).isEqualTo("image/jpeg");
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("p-page-001.jpg");
    }

    @Test
    void imagesToPdfMakesOnePagePerImage() {
        InputFile a = input("a.png", "image/png", TestPdfs.png(300, 200));
        InputFile b = input("b.jpg", "image/jpeg", TestPdfs.jpg(200, 300));
        byte[] out = single(new ImagesToPdfOperation(engine, storage, PageSize.A4).apply(ctx(a, b)));
        assertThat(TestPdfs.pageCount(out)).isEqualTo(2);
    }

    @Test
    void imagesToPdfRejectsPdfInputs() {
        assertThatThrownBy(() -> new ImagesToPdfOperation(engine, storage, PageSize.FIT).apply(ctx(pdf("x.pdf", 1))))
                .isInstanceOf(OperationException.class).hasMessageContaining("JPG or PNG");
    }

    @Test
    void cancellationCheckpointStopsTheOperation() {
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> new MergeOperation(engine, storage).apply(ctx(pdf("a.pdf", 1), pdf("b.pdf", 1))))
                    .isInstanceOf(OperationCancelledException.class);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void baseNameIsSanitised() {
        InputFile weird = input("../../etc/My Report (final).pdf", "application/pdf", TestPdfs.withPages(1));
        assertThat(ctx(weird).baseName()).isEqualTo("etc_My_Report_final_");
    }

    private static List<byte[]> unzip(byte[] zip) throws IOException {
        List<byte[]> entries = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                assertThat(entry.getName()).doesNotContain("/");
                entries.add(in.readAllBytes());
            }
        }
        return entries;
    }
}
