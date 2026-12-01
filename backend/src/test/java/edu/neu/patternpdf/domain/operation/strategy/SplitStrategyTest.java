package edu.neu.patternpdf.domain.operation.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import org.junit.jupiter.api.Test;

class SplitStrategyTest {

    @Test
    void everyPageProducesOneRangePerPage() {
        assertThat(new EveryPageSplit().plan(3))
                .containsExactly(PageRange.single(1), PageRange.single(2), PageRange.single(3));
    }

    @Test
    void rangeSplitFollowsTheSpec() {
        assertThat(new RangeSplit("1-3, 5,8-10").plan(10))
                .containsExactly(new PageRange(1, 3), PageRange.single(5), new PageRange(8, 10));
    }

    @Test
    void rangeSplitRejectsRangesBeyondTheDocument() {
        assertThatThrownBy(() -> new RangeSplit("1-3,9").plan(5))
                .isInstanceOf(OperationException.class)
                .hasMessageContaining("exceeds the document's 5 pages");
    }

    @Test
    void fixedSizeChunksWithShorterTail() {
        assertThat(new FixedSizeSplit(2).plan(5))
                .containsExactly(new PageRange(1, 2), new PageRange(3, 4), PageRange.single(5));
    }

    @Test
    void fixedSizeLargerThanDocumentYieldsOnePart() {
        assertThat(new FixedSizeSplit(10).plan(3)).containsExactly(new PageRange(1, 3));
    }

    @Test
    void fixedSizeRequiresPositiveSize() {
        assertThatThrownBy(() -> new FixedSizeSplit(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
