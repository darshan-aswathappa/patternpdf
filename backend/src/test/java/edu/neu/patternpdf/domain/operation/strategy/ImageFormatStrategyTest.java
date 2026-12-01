package edu.neu.patternpdf.domain.operation.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ImageFormatStrategyTest {

    private final BufferedImage image = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);

    @Test
    void jpgEncodesJpegBytes() throws IOException {
        ImageFormatStrategy jpg = new JpgFormat();
        byte[] bytes = jpg.encode(image);
        assertThat(jpg.format()).isEqualTo(ImageFormat.JPG);
        assertThat(jpg.extension()).isEqualTo("jpg");
        assertThat(jpg.contentType()).isEqualTo("image/jpeg");
        assertThat(bytes[0]).isEqualTo((byte) 0xFF);
        assertThat(bytes[1]).isEqualTo((byte) 0xD8);
        assertThat(ImageIO.read(new ByteArrayInputStream(bytes)).getWidth()).isEqualTo(20);
    }

    @Test
    void pngEncodesPngBytes() throws IOException {
        ImageFormatStrategy png = new PngFormat();
        byte[] bytes = png.encode(image);
        assertThat(png.format()).isEqualTo(ImageFormat.PNG);
        assertThat(png.extension()).isEqualTo("png");
        assertThat(png.contentType()).isEqualTo("image/png");
        assertThat(new String(bytes, 1, 3)).isEqualTo("PNG");
        assertThat(ImageIO.read(new ByteArrayInputStream(bytes)).getHeight()).isEqualTo(10);
    }
}
