package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.PageNumbersOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.PageNumberOptions;
import edu.neu.patternpdf.domain.operation.strategy.PageLabelFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormat;
import edu.neu.patternpdf.domain.operation.strategy.PageNumberFormatStrategy;
import edu.neu.patternpdf.domain.operation.strategy.PageOfTotalFormat;
import edu.neu.patternpdf.domain.operation.strategy.PlainNumberFormat;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the page-numbers tool and picks the
 * {@link PageNumberFormatStrategy} for the chosen format.
 */
@Component
public class PageNumbersOperationProvider implements OperationProvider<PageNumberOptions> {

    private static final List<PageNumberFormatStrategy> STRATEGIES = List.of(new PlainNumberFormat(),
            new PageLabelFormat(), new PageOfTotalFormat());

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(PageNumbersOperation.TYPE,
            "Add Page Numbers", "Number every page, in the corner and style you choose.",
            ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(
                    OptionDescriptor.select("position", "Position", "BOTTOM_CENTER",
                            choice("TOP_LEFT", "Top left"),
                            choice("TOP_CENTER", "Top center"),
                            choice("TOP_RIGHT", "Top right"),
                            choice("BOTTOM_LEFT", "Bottom left"),
                            choice("BOTTOM_CENTER", "Bottom center"),
                            choice("BOTTOM_RIGHT", "Bottom right")),
                    OptionDescriptor.select("format", "Format", "NUMBER",
                            choice("NUMBER", "1"),
                            choice("PAGE_N", "Page 1"),
                            choice("N_OF_TOTAL", "1 of N")),
                    OptionDescriptor.number("startNumber", "Starting number", "1", "Number printed on the first page"),
                    OptionDescriptor.number("fontSize", "Font size",
                            String.valueOf(PageNumberOptions.DEFAULT_FONT_SIZE), "6–72 points")));

    private final PdfEngine engine;
    private final FileStorage storage;
    private final Map<PageNumberFormat, PageNumberFormatStrategy> byFormat = new EnumMap<>(PageNumberFormat.class);

    public PageNumbersOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
        STRATEGIES.forEach(s -> byFormat.put(s.format(), s));
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<PageNumberOptions> optionsType() {
        return PageNumberOptions.class;
    }

    @Override
    public PdfOperation create(PageNumberOptions options) {
        PageNumberFormatStrategy shared = byFormat.get(options.format());
        Trace.flyweight("PageNumbersOperationProvider.create", shared);
        return new PageNumbersOperation(engine, storage, options, shared);
    }
}
