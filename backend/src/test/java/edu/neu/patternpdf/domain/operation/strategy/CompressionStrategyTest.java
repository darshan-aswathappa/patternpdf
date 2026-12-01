package edu.neu.patternpdf.domain.operation.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;

class CompressionStrategyTest {

    private final PdfEngine engine = mock(PdfEngine.class);
    private final PDDocument doc = new PDDocument();

    @Test
    void lightKeepsResolutionAndUsesHighQuality() {
        CompressionStrategy strategy = new LightCompression();
        strategy.compress(doc, engine);
        assertThat(strategy.level()).isEqualTo(CompressionLevel.LIGHT);
        verify(engine).recompressImages(doc, 0.85f, 1.0);
    }

    @Test
    void mediumDownsamplesToThreeQuarters() {
        CompressionStrategy strategy = new MediumCompression();
        strategy.compress(doc, engine);
        assertThat(strategy.level()).isEqualTo(CompressionLevel.MEDIUM);
        verify(engine).recompressImages(doc, 0.65f, 0.75);
    }

    @Test
    void heavyHalvesResolutionAndUsesLowQuality() {
        CompressionStrategy strategy = new HeavyCompression();
        strategy.compress(doc, engine);
        assertThat(strategy.level()).isEqualTo(CompressionLevel.HEAVY);
        verify(engine).recompressImages(doc, 0.45f, 0.5);
    }

    @Test
    void levelsGetProgressivelyMoreAggressive() {
        assertThat(LightCompression.JPEG_QUALITY).isGreaterThan(MediumCompression.JPEG_QUALITY);
        assertThat(MediumCompression.JPEG_QUALITY).isGreaterThan(HeavyCompression.JPEG_QUALITY);
        assertThat(LightCompression.SCALE).isGreaterThan(MediumCompression.SCALE);
        assertThat(MediumCompression.SCALE).isGreaterThan(HeavyCompression.SCALE);
    }
}
