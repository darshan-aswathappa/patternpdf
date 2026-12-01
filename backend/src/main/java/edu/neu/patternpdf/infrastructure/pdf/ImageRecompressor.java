package edu.neu.patternpdf.infrastructure.pdf;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.apache.pdfbox.cos.COSBase;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/**
 * PDFBox-specific helper used by {@link PdfBoxEngine}: walks page and form resources and replaces raster
 * images with smaller JPEG re-encodings. Images that would not shrink, or that carry transparency, are kept.
 */
final class ImageRecompressor {

    private static final int MIN_PIXELS = 64 * 64;

    private final PDDocument document;
    private final float quality;
    private final double scale;
    private final Map<COSStream, Optional<PDImageXObject>> replacements = new IdentityHashMap<>();
    private final Set<COSBase> visitedForms = Collections.newSetFromMap(new IdentityHashMap<>());

    ImageRecompressor(PDDocument document, float quality, double scale) {
        if (quality <= 0f || quality > 1f || scale <= 0d || scale > 1d) {
            throw new IllegalArgumentException("quality and scale must be in (0, 1]");
        }
        this.document = document;
        this.quality = quality;
        this.scale = scale;
    }

    void run() throws IOException {
        for (PDPage page : document.getPages()) {
            processResources(page.getResources());
        }
    }

    private void processResources(PDResources resources) throws IOException {
        if (resources == null) {
            return;
        }
        List<COSName> names = new ArrayList<>();
        resources.getXObjectNames().forEach(names::add);
        for (COSName name : names) {
            PDXObject xobject = resources.getXObject(name);
            if (xobject instanceof PDImageXObject image) {
                Optional<PDImageXObject> replacement = replacementFor(image);
                if (replacement.isPresent()) {
                    resources.put(name, replacement.get());
                }
            } else if (xobject instanceof PDFormXObject form && visitedForms.add(form.getCOSObject())) {
                processResources(form.getResources());
            }
        }
    }

    private Optional<PDImageXObject> replacementFor(PDImageXObject image) throws IOException {
        COSStream key = image.getCOSObject();
        Optional<PDImageXObject> cached = replacements.get(key);
        if (cached != null) {
            return cached;
        }
        Optional<PDImageXObject> result = recompress(image);
        replacements.put(key, result);
        return result;
    }

    private Optional<PDImageXObject> recompress(PDImageXObject image) throws IOException {
        boolean masked = image.getSoftMask() != null || image.getCOSObject().containsKey(COSName.MASK);
        if (image.isStencil() || masked || (long) image.getWidth() * image.getHeight() < MIN_PIXELS) {
            return Optional.empty();
        }
        BufferedImage source = image.getImage();
        if (source.getColorModel().hasAlpha()) {
            return Optional.empty();
        }
        PDImageXObject candidate = JPEGFactory.createFromImage(document, toScaledRgb(source), quality);
        boolean smaller = candidate.getCOSObject().getLength() < image.getCOSObject().getLength();
        return smaller ? Optional.of(candidate) : Optional.empty();
    }

    private BufferedImage toScaledRgb(BufferedImage source) {
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return target;
    }
}
