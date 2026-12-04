package edu.neu.patternpdf.infrastructure.pdf;

/**
 * Where to draw one piece of text: the point the text is centred on, plus a counter-clockwise rotation
 * in degrees around that point.
 */
public record Placement(float centerX, float centerY, float angleDegrees) {

    public static Placement at(float centerX, float centerY) {
        return new Placement(centerX, centerY, 0f);
    }
}
