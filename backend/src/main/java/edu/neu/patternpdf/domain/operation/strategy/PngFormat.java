package edu.neu.patternpdf.domain.operation.strategy;

import java.awt.image.BufferedImage;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Lossless PNG output for rendered pages (sharper text, larger files).
 */
public final class PngFormat implements ImageFormatStrategy {

    @Override
    public ImageFormat format() {
        return ImageFormat.PNG;
    }

    @Override
    public String extension() {
        return "png";
    }

    @Override
    public String contentType() {
        return "image/png";
    }

    @Override
    public byte[] encode(BufferedImage image) {
        return ImageEncoding.write(image, "png");
    }
}
