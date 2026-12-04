package edu.neu.patternpdf.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.domain.operation.options.PageNumberOptions;
import edu.neu.patternpdf.domain.operation.options.WatermarkOptions;
import edu.neu.patternpdf.domain.operation.strategy.CenterPosition;
import edu.neu.patternpdf.domain.operation.strategy.DiagonalPosition;
import edu.neu.patternpdf.domain.operation.strategy.PageLabelFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberPosition;
import edu.neu.patternpdf.domain.operation.strategy.PageOfTotalFormat;
import edu.neu.patternpdf.domain.operation.strategy.TiledPosition;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPosition;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.TestPdfs;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Watermark and page numbers end-to-end against real PDFBox. */
class StampingOperationsTest {

    private final PdfEngine engine = new PdfBoxEngine();
    private final InMemoryFileStorage storage = new InMemoryFileStorage();

    private OperationContext ctx(int pages) {
        InputFile input = new InputFile(UUID.randomUUID(), storage.put(TestPdfs.withPages(pages)), "report.pdf",
                "application/pdf");
        return new OperationContext(List.of(input), new MergeOptions(), "client", null);
    }

    private static String squash(String text) {
        return text.replaceAll("\\s+", "");
    }

    private byte[] output(OperationResult result) {
        assertThat(result.outputs()).hasSize(1);
        return storage.read(result.outputs().get(0).storageKey());
    }

    @Test
    void watermarkStampsTextOnEveryPage() {
        WatermarkOptions options = WatermarkOptions.builder().text("CONFIDENTIAL").build();
        OperationResult result = new WatermarkOperation(engine, storage, options, new CenterPosition()).apply(ctx(3));
        byte[] pdf = output(result);
        assertThat(TestPdfs.pageCount(pdf)).isEqualTo(3);
        for (int page = 1; page <= 3; page++) {
            // rotated text comes back from the text stripper broken across lines, so compare without whitespace
            assertThat(squash(TestPdfs.textOfPage(pdf, page))).contains("CONFIDENTIAL").contains("Page" + page);
        }
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("report-watermark.pdf");
    }

    @Test
    void diagonalAndTiledLayoutsBothProduceReadableText() {
        WatermarkOptions diagonal = WatermarkOptions.builder().text("DRAFT").position(WatermarkPosition.DIAGONAL).build();
        byte[] one = output(new WatermarkOperation(engine, storage, diagonal, new DiagonalPosition()).apply(ctx(1)));
        assertThat(squash(TestPdfs.textOf(one))).contains("DRAFT");

        WatermarkOptions tiled = WatermarkOptions.builder().text("COPY").fontSize(20)
                .position(WatermarkPosition.TILED).rotation(0).build();
        byte[] many = output(new WatermarkOperation(engine, storage, tiled, new TiledPosition()).apply(ctx(1)));
        int occurrences = TestPdfs.textOf(many).split("COPY", -1).length - 1;
        assertThat(occurrences).isGreaterThan(5);
    }

    @Test
    void watermarkRejectsCharactersTheBuiltInFontCannotDraw() {
        WatermarkOptions options = WatermarkOptions.builder().text("机密").build();
        WatermarkOperation op = new WatermarkOperation(engine, storage, options, new CenterPosition());
        assertThatThrownBy(() -> op.apply(ctx(1)))
                .isInstanceOf(PdfProcessingException.class).hasMessageContaining("cannot draw");
    }

    @Test
    void pageNumbersPrintTheFormattedLabelOnEachPage() {
        PageNumberOptions options = PageNumberOptions.builder().format(PageNumberFormat.N_OF_TOTAL).startNumber(3)
                .position(PageNumberPosition.TOP_RIGHT).build();
        byte[] pdf = output(new PageNumbersOperation(engine, storage, options, new PageOfTotalFormat()).apply(ctx(2)));
        assertThat(TestPdfs.textOfPage(pdf, 1)).contains("3 of 4");
        assertThat(TestPdfs.textOfPage(pdf, 2)).contains("4 of 4");
    }

    @Test
    void pageNumbersUseTheInjectedFormat() {
        PageNumberOptions options = PageNumberOptions.builder().format(PageNumberFormat.PAGE_N).build();
        byte[] pdf = output(new PageNumbersOperation(engine, storage, options, new PageLabelFormat()).apply(ctx(1)));
        assertThat(TestPdfs.textOf(pdf)).contains("Page 1");
    }

    @Test
    void bothToolsWorkOnExactlyOnePdf() {
        InputFile a = new InputFile(UUID.randomUUID(), storage.put(TestPdfs.withPages(1)), "a.pdf", "application/pdf");
        InputFile b = new InputFile(UUID.randomUUID(), storage.put(TestPdfs.withPages(1)), "b.pdf", "application/pdf");
        OperationContext two = new OperationContext(List.of(a, b), new MergeOptions(), "client", null);
        WatermarkOperation watermark = new WatermarkOperation(engine, storage,
                WatermarkOptions.builder().text("X").build(), new CenterPosition());
        PageNumbersOperation numbers = new PageNumbersOperation(engine, storage, PageNumberOptions.builder().build(),
                new PageLabelFormat());
        assertThatThrownBy(() -> watermark.apply(two)).isInstanceOf(OperationException.class)
                .hasMessageContaining("exactly one");
        assertThatThrownBy(() -> numbers.apply(two)).isInstanceOf(OperationException.class)
                .hasMessageContaining("exactly one");
    }
}
