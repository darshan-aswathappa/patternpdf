package edu.neu.patternpdf.domain.operation.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import edu.neu.patternpdf.infrastructure.pdf.PageBox;
import edu.neu.patternpdf.infrastructure.pdf.Placement;
import java.util.List;
import org.junit.jupiter.api.Test;

class WatermarkPositionStrategyTest {

    private static final PageBox A4 = new PageBox(595f, 842f);

    @Test
    void centerPlacesOnceInTheMiddleAtTheUserRotation() {
        List<Placement> placements = new CenterPosition().place(A4, 200f, 48f, 30);
        assertThat(placements).containsExactly(new Placement(297.5f, 421f, 30f));
    }

    @Test
    void diagonalFollowsThePageDiagonalAndIgnoresUserRotation() {
        List<Placement> placements = new DiagonalPosition().place(A4, 200f, 48f, 0);
        assertThat(placements).hasSize(1);
        Placement p = placements.get(0);
        assertThat(p.centerX()).isEqualTo(297.5f);
        assertThat(p.centerY()).isEqualTo(421f);
        double expected = Math.toDegrees(Math.atan2(842, 595));
        assertThat((double) p.angleDegrees()).isCloseTo(expected, within(0.01));
    }

    @Test
    void diagonalOfASquarePageIsFortyFiveDegrees() {
        Placement p = new DiagonalPosition().place(new PageBox(500f, 500f), 10f, 12f, 90).get(0);
        assertThat((double) p.angleDegrees()).isCloseTo(45.0, within(0.001));
    }

    @Test
    void tiledCoversThePageInAStaggeredGrid() {
        List<Placement> tiles = new TiledPosition().place(A4, 100f, 20f, 45);
        assertThat(tiles.size()).isGreaterThan(10);
        assertThat(tiles).allMatch(t -> t.angleDegrees() == 45f);
        assertThat(tiles).anyMatch(t -> t.centerY() < A4.height() / 4);
        assertThat(tiles).anyMatch(t -> t.centerY() > A4.height() * 3 / 4);
        assertThat(tiles).anyMatch(t -> t.centerX() < A4.width() / 4);
        assertThat(tiles).anyMatch(t -> t.centerX() > A4.width() * 3 / 4);
        float firstRowX = tiles.stream().filter(t -> t.centerY() == tiles.get(0).centerY())
                .map(Placement::centerX).findFirst().orElseThrow();
        float secondRowY = tiles.stream().map(Placement::centerY).filter(y -> y > tiles.get(0).centerY())
                .findFirst().orElseThrow();
        float secondRowX = tiles.stream().filter(t -> t.centerY() == secondRowY)
                .map(Placement::centerX).findFirst().orElseThrow();
        assertThat(secondRowX).as("rows are staggered").isNotEqualTo(firstRowX);
    }

    @Test
    void tiledIsCappedForTinyTextOnHugePages() {
        List<Placement> tiles = new TiledPosition().place(new PageBox(14_400f, 14_400f), 5f, 8f, 0);
        assertThat(tiles).hasSize(TiledPosition.MAX_TILES);
    }

    @Test
    void eachStrategyReportsItsPosition() {
        assertThat(new CenterPosition().position()).isEqualTo(WatermarkPosition.CENTER);
        assertThat(new DiagonalPosition().position()).isEqualTo(WatermarkPosition.DIAGONAL);
        assertThat(new TiledPosition().position()).isEqualTo(WatermarkPosition.TILED);
    }
}
