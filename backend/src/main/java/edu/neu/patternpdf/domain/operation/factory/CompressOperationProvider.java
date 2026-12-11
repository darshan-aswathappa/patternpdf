package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.CompressOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.CompressOptions;
import edu.neu.patternpdf.domain.operation.strategy.CompressionLevel;
import edu.neu.patternpdf.domain.operation.strategy.CompressionStrategy;
import edu.neu.patternpdf.domain.operation.strategy.HeavyCompression;
import edu.neu.patternpdf.domain.operation.strategy.LightCompression;
import edu.neu.patternpdf.domain.operation.strategy.MediumCompression;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the compress tool and selects a {@link CompressionStrategy} by
 * level. Adding a level means
 * adding one strategy to {@link #STRATEGIES}; no branching anywhere else.
 */
@Component
public class CompressOperationProvider implements OperationProvider<CompressOptions> {

    private static final List<CompressionStrategy> STRATEGIES = List.of(new LightCompression(), new MediumCompression(),
            new HeavyCompression());

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(CompressOperation.TYPE, "Compress PDF",
            "Reduce file size by downsampling and recompressing images.", ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(OptionDescriptor.select("level", "Compression level", "MEDIUM",
                    choice("LIGHT", "Light - best quality"),
                    choice("MEDIUM", "Medium - balanced"),
                    choice("HEAVY", "Heavy - smallest file"))));

    private final PdfEngine engine;
    private final FileStorage storage;
    private final Map<CompressionLevel, CompressionStrategy> byLevel = new EnumMap<>(CompressionLevel.class);

    public CompressOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
        STRATEGIES.forEach(s -> byLevel.put(s.level(), s));
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<CompressOptions> optionsType() {
        return CompressOptions.class;
    }

    @Override
    public PdfOperation create(CompressOptions options) {
        CompressionStrategy shared = byLevel.get(options.level());
        Trace.flyweight("CompressOperationProvider.create", shared);
        return new CompressOperation(engine, storage, shared);
    }
}
