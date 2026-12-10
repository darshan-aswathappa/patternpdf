package edu.neu.patternpdf.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PagePlanTest {

    @Test
    void parsesOrderAndRotation() {
        PagePlan plan = PagePlan.parse("3:90, 1 ,2:270", 3);
        assertThat(plan.pages()).containsExactly(3, 1, 2);
        assertThat(plan.entries()).extracting(PagePlan.Entry::rotation).containsExactly(90, 0, 270);
    }

    @Test
    void pagesLeftOutAreDeleted() {
        assertThat(PagePlan.parse("2", 5).pages()).containsExactly(2);
    }

    @Test
    void rejectsPagesOutsideTheDocument() {
        assertThatThrownBy(() -> PagePlan.parse("1,4", 3)).isInstanceOf(OperationException.class)
                .hasMessageContaining("Page 4");
        assertThatThrownBy(() -> PagePlan.parse("0", 3)).isInstanceOf(OperationException.class);
    }

    @Test
    void rejectsDuplicatePages() {
        assertThatThrownBy(() -> PagePlan.parse("1,2,1", 3)).isInstanceOf(OperationException.class)
                .hasMessageContaining("more than once");
    }

    @Test
    void rejectsBadRotationAndSyntax() {
        assertThatThrownBy(() -> PagePlan.parse("1:45", 3)).isInstanceOf(OperationException.class);
        assertThatThrownBy(() -> PagePlan.parse("a,b", 3)).isInstanceOf(OperationException.class);
        assertThatThrownBy(() -> PagePlan.parse(" ", 3)).isInstanceOf(OperationException.class);
    }

    @Test
    void syntaxPatternMatchesWhatTheUiSends() {
        assertThat("3:90,1,2").matches(PagePlan.SYNTAX);
        assertThat("1:45").doesNotMatch(PagePlan.SYNTAX);
        assertThat("1,,2").doesNotMatch(PagePlan.SYNTAX);
    }
}
