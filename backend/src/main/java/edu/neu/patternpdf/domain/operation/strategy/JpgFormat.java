package edu.neu.patternpdf.domain.operation.strategy;

import java.awt.image.BufferedImage;

/**
 * Pattern: Strategy - Role: ConcreteStrategy
 * Why: Lossy, small JPEG output for rendered pages.
 */
public final class JpgFormat implements ImageFormatStrategy {

    @Override
    public ImageFormat format() {
        return ImageFormat.JPG;
    }

    @Override
    public String extension() {
        return "jpg";
    }

    @Override
    public String contentType() {
        return "image/jpeg";
    }

    @Override
    public byte[] encode(BufferedImage image) {
        return ImageEncoding.write(image, "jpg");
    }
}
