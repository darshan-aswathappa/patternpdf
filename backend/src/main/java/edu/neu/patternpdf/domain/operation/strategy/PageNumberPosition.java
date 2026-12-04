package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;

/** The six spots a page number can go; each knows how to place a label of a given width. */
public enum PageNumberPosition {
    TOP_LEFT(Horizontal.LEFT, true),
    TOP_CENTER(Horizontal.CENTER, true),
    TOP_RIGHT(Horizontal.RIGHT, true),
    BOTTOM_LEFT(Horizontal.LEFT, false),
    BOTTOM_CENTER(Horizontal.CENTER, false),
    BOTTOM_RIGHT(Horizontal.RIGHT, false);

    /** Distance from the page edge, in points (half an inch). */
    static final float MARGIN = 36f;

    private enum Horizontal { LEFT, CENTER, RIGHT }

    private final Horizontal horizontal;
    private final boolean top;

    PageNumberPosition(Horizontal horizontal, boolean top) {
        this.horizontal = horizontal;
        this.top = top;
    }

    /** Centre point for a label of {@code textWidth} points on the given page. */
    public Placement place(PageBox page, float textWidth) {
        float x = switch (horizontal) {
            case LEFT -> MARGIN + textWidth / 2;
            case CENTER -> page.width() / 2;
            case RIGHT -> page.width() - MARGIN - textWidth / 2;
        };
        float y = top ? page.height() - MARGIN : MARGIN;
        return Placement.at(x, y);
    }
}
