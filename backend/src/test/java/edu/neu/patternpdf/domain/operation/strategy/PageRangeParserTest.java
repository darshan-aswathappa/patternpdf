package edu.neu.patternpdf.domain.operation.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class PageRangeParserTest {

    @Test
    void parsesSinglesAndRangesWithWhitespace() {
        assertThat(PageRangeParser.parse(" 2 , 4 - 6 ", 10))
                .containsExactly(PageRange.single(2), new PageRange(4, 6));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "a", "1-", "-3", "3-1", "0", "1,,2", "1-2-3"})
    void rejectsMalformedSpecs(String spec) {
        assertThatThrownBy(() -> PageRangeParser.parse(spec, 10)).isInstanceOf(OperationException.class);
    }

    @Test
    void rejectsHugeNumbersGracefully() {
        assertThatThrownBy(() -> PageRangeParser.parse("99999999999", 10))
                .isInstanceOf(OperationException.class)
                .hasMessageContaining("too large");
    }

    @Test
    void syntaxRegexMatchesValidSpecsOnly() {
        assertThat("1-3,5,8-10").matches(PageRangeParser.SYNTAX);
        assertThat("1 - 3 , 5").matches(PageRangeParser.SYNTAX);
        assertThat("1-3;5").doesNotMatch(PageRangeParser.SYNTAX);
    }
}
