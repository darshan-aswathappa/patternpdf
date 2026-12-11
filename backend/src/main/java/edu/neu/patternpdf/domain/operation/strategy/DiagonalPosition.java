package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;
import java.util.List;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: One watermark from the bottom-left to the top-right corner. The angle
 * follows the page's own
 * diagonal, so the user's rotation is ignored.
 */
public final class DiagonalPosition implements WatermarkPositionStrategy {

    @Override
    public WatermarkPosition position() {
        return WatermarkPosition.DIAGONAL;
    }

    @Override
    public List<Placement> place(PageBox page, float textWidth, float fontSize, int rotation) {
        float angle = (float) Math.toDegrees(Math.atan2(page.height(), page.width()));
        return List.of(new Placement(page.width() / 2, page.height() / 2, angle));
    }
}
