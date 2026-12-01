package edu.neu.patternpdf.infrastructure.pdf;

/** An inclusive, 1-based range of pages. */
public record PageRange(int start, int end) {

    public PageRange {
        if (start < 1 || end < start) {
            throw new IllegalArgumentException("Invalid page range " + start + "-" + end);
        }
    }

    public static PageRange single(int page) {
        return new PageRange(page, page);
    }

    public int length() {
        return end - start + 1;
    }

    public boolean contains(int page) {
        return page >= start && page <= end;
    }

    @Override
    public String toString() {
        return start == end ? Integer.toString(start) : start + "-" + end;
    }
}
