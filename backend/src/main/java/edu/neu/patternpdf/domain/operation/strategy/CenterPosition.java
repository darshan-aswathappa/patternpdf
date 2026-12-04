package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;
import java.util.List;

/**
 * Pattern: Strategy — Role: ConcreteStrategy
 * Why: One watermark in the middle of the page, at the user's rotation.
 */
public final class CenterPosition implements WatermarkPositionStrategy {

    @Override
    public WatermarkPosition position() {
        return WatermarkPosition.CENTER;
    }

    @Override
    public List<Placement> place(PageBox page, float textWidth, float fontSize, int rotation) {
        return List.of(new Placement(page.width() / 2, page.height() / 2, rotation));
    }
}
