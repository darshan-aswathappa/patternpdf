package edu.neu.patternpdf.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.domain.operation.options.OrganizeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.TestPdfs;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrganizeOperationTest {

    private final InMemoryFileStorage storage = new InMemoryFileStorage();

    private byte[] organize(byte[] pdf, String plan) {
        InputFile input = new InputFile(UUID.randomUUID(), storage.put(pdf), "doc.pdf", "application/pdf");
        OperationContext ctx = new OperationContext(List.of(input), new MergeOptions(), "client", null);
        OperationResult result = new OrganizeOperation(new PdfBoxEngine(), storage, new OrganizeOptions(plan)).apply(ctx);
        assertThat(result.outputs()).hasSize(1);
        return storage.read(result.outputs().get(0).storageKey());
    }

    @Test
    void reordersPages() {
        byte[] out = organize(TestPdfs.withPages(3), "3,1,2");
        assertThat(TestPdfs.pageCount(out)).isEqualTo(3);
        assertThat(TestPdfs.textOfPage(out, 1)).contains("Page 3");
        assertThat(TestPdfs.textOfPage(out, 2)).contains("Page 1");
        assertThat(TestPdfs.textOfPage(out, 3)).contains("Page 2");
    }

    @Test
    void deletesPagesThatAreLeftOut() {
        byte[] out = organize(TestPdfs.withPages(4), "4,2");
        assertThat(TestPdfs.pageCount(out)).isEqualTo(2);
        assertThat(TestPdfs.textOfPage(out, 1)).contains("Page 4");
        assertThat(TestPdfs.textOfPage(out, 2)).contains("Page 2");
    }

    @Test
    void rotatesOnlyTheNamedPages() {
        byte[] out = organize(TestPdfs.withPages(2), "2:90,1");
        assertThat(TestPdfs.rotationOf(out, 1)).isEqualTo(90);
        assertThat(TestPdfs.rotationOf(out, 2)).isZero();
    }

    @Test
    void failsClearlyWhenAPageDoesNotExist() {
        assertThatThrownBy(() -> organize(TestPdfs.withPages(2), "1,5"))
                .isInstanceOf(OperationException.class).hasMessageContaining("Page 5");
    }
}
