package edu.neu.patternpdf.domain.operation.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;
import org.junit.jupiter.api.Test;

class PageNumberFormatStrategyTest {

    private static final PageBox LETTER = new PageBox(612f, 792f);

    @Test
    void plainNumber() {
        assertThat(new PlainNumberFormat().label(7, 12)).isEqualTo("7");
        assertThat(new PlainNumberFormat().format()).isEqualTo(PageNumberFormat.NUMBER);
    }

    @Test
    void pageLabel() {
        assertThat(new PageLabelFormat().label(7, 12)).isEqualTo("Page 7");
        assertThat(new PageLabelFormat().format()).isEqualTo(PageNumberFormat.PAGE_N);
    }

    @Test
    void pageOfTotal() {
        assertThat(new PageOfTotalFormat().label(7, 12)).isEqualTo("7 of 12");
        assertThat(new PageOfTotalFormat().format()).isEqualTo(PageNumberFormat.N_OF_TOTAL);
    }

    @Test
    void positionsSitInsideTheMarginOfTheRightCorner() {
        float width = 40f;
        float margin = PageNumberPosition.MARGIN;
        assertThat(PageNumberPosition.BOTTOM_LEFT.place(LETTER, width))
                .isEqualTo(Placement.at(margin + width / 2, margin));
        assertThat(PageNumberPosition.BOTTOM_CENTER.place(LETTER, width))
                .isEqualTo(Placement.at(306f, margin));
        assertThat(PageNumberPosition.BOTTOM_RIGHT.place(LETTER, width))
                .isEqualTo(Placement.at(612f - margin - width / 2, margin));
        assertThat(PageNumberPosition.TOP_LEFT.place(LETTER, width).centerY()).isEqualTo(792f - margin);
        assertThat(PageNumberPosition.TOP_CENTER.place(LETTER, width).centerX()).isEqualTo(306f);
        assertThat(PageNumberPosition.TOP_RIGHT.place(LETTER, width).centerX()).isEqualTo(612f - margin - width / 2);
    }
}
