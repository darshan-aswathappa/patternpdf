package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;
import java.util.List;

/**
 * Pattern: Strategy - Role: Strategy
 * Why: Where the watermark goes (once in the middle, corner to corner, or
 * repeated across the page) is chosen
 * by the user at runtime. Each layout is one class; the watermark operation
 * never branches on the position.
 */
public interface WatermarkPositionStrategy {

    WatermarkPosition position();

    /**
     * Computes where to draw the text on one page.
     *
     * @param page      the page size
     * @param textWidth rendered width of the watermark text, in points
     * @param fontSize  font size in points
     * @param rotation  user-chosen rotation in degrees (counter-clockwise)
     */
    List<Placement> place(PageBox page, float textWidth, float fontSize, int rotation);
}
