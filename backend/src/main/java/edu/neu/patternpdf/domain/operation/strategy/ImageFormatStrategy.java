package edu.neu.patternpdf.domain.operation.strategy;

import java.awt.image.BufferedImage;

/**
 * Pattern: Strategy - Role: Strategy
 * Why: The output image format is chosen at runtime; each format knows its
 * encoder, extension and MIME type.
 */
public interface ImageFormatStrategy {

    ImageFormat format();

    String extension();

    String contentType();

    byte[] encode(BufferedImage image);
}
