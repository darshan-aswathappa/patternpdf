package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.infrastructure.pdf.PageRange;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses page specifications such as {@code "1-3, 5, 8-10"} and checks them against a page count. */
public final class PageRangeParser {

    /** Syntax-only check, usable in bean validation before the page count is known. */
    public static final String SYNTAX = "^\\s*\\d+\\s*(-\\s*\\d+\\s*)?(,\\s*\\d+\\s*(-\\s*\\d+\\s*)?)*$";

    private static final Pattern PART = Pattern.compile("^(\\d+)(?:-(\\d+))?$");

    private PageRangeParser() {
    }

    public static List<PageRange> parse(String spec, int pageCount) {
        if (spec == null || spec.isBlank()) {
            throw new OperationException("Page ranges must not be empty");
        }
        List<PageRange> ranges = new ArrayList<>();
        for (String raw : spec.split(",")) {
            ranges.add(parsePart(raw.replaceAll("\\s+", ""), pageCount));
        }
        return List.copyOf(ranges);
    }

    private static PageRange parsePart(String part, int pageCount) {
        Matcher m = PART.matcher(part);
        if (!m.matches()) {
            throw new OperationException("Invalid page range '" + part + "'. Use a format like 1-3,5,8-10");
        }
        int start = parsePage(m.group(1));
        int end = m.group(2) == null ? start : parsePage(m.group(2));
        if (start < 1 || end < start) {
            throw new OperationException("Invalid page range '" + part + "'");
        }
        if (end > pageCount) {
            throw new OperationException("Page range '" + part + "' exceeds the document's " + pageCount + " pages");
        }
        return new PageRange(start, end);
    }

    private static int parsePage(String digits) {
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            throw new OperationException("Page number '" + digits + "' is too large");
        }
    }
}
