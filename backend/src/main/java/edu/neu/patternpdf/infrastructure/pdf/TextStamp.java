package edu.neu.patternpdf.infrastructure.pdf;

import java.util.List;

/**
 * Text to draw on top of a page, in a built-in font. {@code opacity} and {@code gray} are 0–1;
 * the same text is drawn once per placement.
 */
public record TextStamp(String text, float fontSize, boolean bold, float opacity, float gray,
                        List<Placement> placements) {

    public TextStamp {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Stamp text must not be blank");
        }
        if (fontSize <= 0) {
            throw new IllegalArgumentException("Font size must be positive");
        }
        if (opacity < 0 || opacity > 1 || gray < 0 || gray > 1) {
            throw new IllegalArgumentException("Opacity and gray must be between 0 and 1");
        }
        placements = List.copyOf(placements);
    }
}
