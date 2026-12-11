package edu.neu.patternpdf.domain.operation.strategy;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;
import java.util.ArrayList;
import java.util.List;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Repeats the watermark in a staggered grid that covers the whole page, so
 * it cannot be cropped out.
 */
public final class TiledPosition implements WatermarkPositionStrategy {

    /**
     * Upper bound so a tiny font on a huge page cannot produce thousands of text
     * runs.
     */
    static final int MAX_TILES = 400;
    private static final float HORIZONTAL_GAP = 2f;
    private static final float ROW_HEIGHT = 4f;

    @Override
    public WatermarkPosition position() {
        return WatermarkPosition.TILED;
    }

    @Override
    public List<Placement> place(PageBox page, float textWidth, float fontSize, int rotation) {
        float stepX = textWidth + fontSize * HORIZONTAL_GAP;
        float stepY = fontSize * ROW_HEIGHT;
        List<Placement> tiles = new ArrayList<>();
        int row = 0;
        for (float y = stepY / 2; y < page.height() && tiles.size() < MAX_TILES; y += stepY, row++) {
            float offset = row % 2 == 0 ? stepX / 2 : stepX;
            for (float x = offset - stepX / 2; x < page.width() + stepX / 2 && tiles.size() < MAX_TILES; x += stepX) {
                tiles.add(new Placement(x, y, rotation));
            }
        }
        return tiles;
    }
}
