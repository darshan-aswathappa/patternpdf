package edu.neu.patternpdf.domain.validation;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Pattern: Chain of Responsibility - Role: ConcreteHandler
 * Why: A file can carry the right magic bytes yet be unreadable; this handler
 * parses it to be sure.
 */
public class CorruptionValidator extends UploadValidator {

    private final PdfEngine engine;

    public CorruptionValidator(PdfEngine engine) {
        this.engine = engine;
    }

    @Override
    protected void check(UploadCandidate candidate) {
        if (candidate.isPdf() && candidate.inspection(engine).corrupted()) {
            throw reject(candidate, "PDF is damaged and cannot be read");
        }
        if (candidate.detectedType().isImage() && !isReadableImage(candidate.content())) {
            throw reject(candidate, "image is damaged and cannot be read");
        }
    }

    private static boolean isReadableImage(byte[] content) {
        try {
            return ImageIO.read(new ByteArrayInputStream(content)) != null;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    @Override
    public String name() {
        return "corruption";
    }
}
