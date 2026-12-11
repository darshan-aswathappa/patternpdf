package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.SplitOperation;
import edu.neu.patternpdf.domain.operation.options.SplitOptions;
import edu.neu.patternpdf.domain.operation.strategy.EveryPageSplit;
import edu.neu.patternpdf.domain.operation.strategy.FixedSizeSplit;
import edu.neu.patternpdf.domain.operation.strategy.RangeSplit;
import edu.neu.patternpdf.domain.operation.strategy.SplitStrategy;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the split tool and picks the {@link SplitStrategy} matching
 * the requested mode.
 */
@Component
public class SplitOperationProvider implements OperationProvider<SplitOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(SplitOperation.TYPE, "Split PDF",
            "Split a PDF into several files. Multiple outputs are zipped.", ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(
                    OptionDescriptor.select("mode", "Split mode", "EVERY_PAGE",
                            choice("EVERY_PAGE", "Every page"),
                            choice("RANGES", "By page ranges"),
                            choice("FIXED_SIZE", "Every N pages")),
                    OptionDescriptor.text("ranges", "Page ranges", true, "e.g. 1-3,5,8-10 - one file per range")
                            .visibleWhen("mode", "RANGES"),
                    OptionDescriptor.number("pagesPerFile", "Pages per file", "2", "Size of each chunk")
                            .visibleWhen("mode", "FIXED_SIZE")),
            ToolDescriptor.OutputKind.ZIP);

    private final PdfEngine engine;
    private final FileStorage storage;

    public SplitOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<SplitOptions> optionsType() {
        return SplitOptions.class;
    }

    @Override
    public PdfOperation create(SplitOptions options) {
        return new SplitOperation(engine, storage, strategyFor(options));
    }

    static SplitStrategy strategyFor(SplitOptions options) {
        return switch (options.mode()) {
            case EVERY_PAGE -> new EveryPageSplit();
            case RANGES -> new RangeSplit(options.ranges());
            case FIXED_SIZE -> new FixedSizeSplit(options.pagesPerFile());
        };
    }
}
