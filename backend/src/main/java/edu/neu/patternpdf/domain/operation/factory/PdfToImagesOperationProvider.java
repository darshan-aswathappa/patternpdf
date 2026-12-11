package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.PdfToImagesOperation;
import edu.neu.patternpdf.domain.operation.options.PdfToImagesOptions;
import edu.neu.patternpdf.domain.operation.strategy.ImageFormat;
import edu.neu.patternpdf.domain.operation.strategy.ImageFormatStrategy;
import edu.neu.patternpdf.domain.operation.strategy.JpgFormat;
import edu.neu.patternpdf.domain.operation.strategy.PngFormat;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the PDF→images tool and selects an
 * {@link ImageFormatStrategy}.
 */
@Component
public class PdfToImagesOperationProvider implements OperationProvider<PdfToImagesOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(PdfToImagesOperation.TYPE, "PDF to Images",
            "Render each page as a JPG or PNG image. Multiple pages are zipped.", ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(
                    OptionDescriptor.select("format", "Image format", "JPG",
                            choice("JPG", "JPG"), choice("PNG", "PNG")),
                    OptionDescriptor.select("dpi", "Resolution", "150",
                            choice("72", "72 DPI - screen"),
                            choice("150", "150 DPI - standard"),
                            choice("300", "300 DPI - print"))),
            ToolDescriptor.OutputKind.ZIP);

    private final PdfEngine engine;
    private final FileStorage storage;
    private final Map<ImageFormat, ImageFormatStrategy> formats = new EnumMap<>(ImageFormat.class);

    public PdfToImagesOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
        List.of(new JpgFormat(), new PngFormat()).forEach(f -> formats.put(f.format(), f));
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<PdfToImagesOptions> optionsType() {
        return PdfToImagesOptions.class;
    }

    @Override
    public PdfOperation create(PdfToImagesOptions options) {
        ImageFormatStrategy shared = formats.get(options.format());
        Trace.flyweight("PdfToImagesOperationProvider.create", shared);
        return new PdfToImagesOperation(engine, storage, shared, options.dpi());
    }
}
