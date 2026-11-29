package edu.neu.patternpdf.domain.operation.strategy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Shared javax.imageio plumbing for the image format strategies. */
final class ImageEncoding {

    private ImageEncoding() {
    }

    static byte[] write(BufferedImage image, String imageIoFormat) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, imageIoFormat, out)) {
                throw new IllegalStateException("No ImageIO writer for " + imageIoFormat);
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not encode image as " + imageIoFormat, e);
        }
    }
}
