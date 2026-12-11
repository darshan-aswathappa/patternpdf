package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.WatermarkOperation;
import edu.neu.patternpdf.domain.operation.options.WatermarkOptions;
import edu.neu.patternpdf.domain.operation.strategy.CenterPosition;
import edu.neu.patternpdf.domain.operation.strategy.DiagonalPosition;
import edu.neu.patternpdf.domain.operation.strategy.TiledPosition;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPosition;
import edu.neu.patternpdf.domain.operation.strategy.WatermarkPositionStrategy;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the watermark tool and picks the
 * {@link WatermarkPositionStrategy} for the chosen layout.
 * Phase 1 classes did not change to add this tool (Open/Closed).
 */
@Component
public class WatermarkOperationProvider implements OperationProvider<WatermarkOptions> {

        private static final List<WatermarkPositionStrategy> STRATEGIES = List.of(new CenterPosition(),
                        new DiagonalPosition(), new TiledPosition());

        private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(WatermarkOperation.TYPE, "Add Watermark",
                        "Stamp text such as CONFIDENTIAL on every page.", ToolDescriptor.InputKind.PDF, 1, 1,
                        List.of(
                                        OptionDescriptor.text("text", "Watermark text", true,
                                                        "Up to 100 characters, e.g. CONFIDENTIAL"),
                                        OptionDescriptor.select("position", "Position", "DIAGONAL",
                                                        choice("CENTER", "Center"),
                                                        choice("DIAGONAL", "Diagonal - corner to corner"),
                                                        choice("TILED", "Tiled - repeated across the page")),
                                        OptionDescriptor.number("fontSize", "Font size",
                                                        String.valueOf(WatermarkOptions.DEFAULT_FONT_SIZE),
                                                        "8–200 points"),
                                        OptionDescriptor.number("opacity", "Opacity (%)",
                                                        String.valueOf(WatermarkOptions.DEFAULT_OPACITY),
                                                        "5–100; lower is more transparent"),
                                        OptionDescriptor.number("rotation", "Rotation (°)",
                                                        String.valueOf(WatermarkOptions.DEFAULT_ROTATION),
                                                        "0–359 counter-clockwise; ignored for Diagonal")));

        private final PdfEngine engine;
        private final FileStorage storage;
        private final Map<WatermarkPosition, WatermarkPositionStrategy> byPosition = new EnumMap<>(
                        WatermarkPosition.class);

        public WatermarkOperationProvider(PdfEngine engine, FileStorage storage) {
                this.engine = engine;
                this.storage = storage;
                STRATEGIES.forEach(s -> byPosition.put(s.position(), s));
        }

        @Override
        public ToolDescriptor descriptor() {
                return DESCRIPTOR;
        }

        @Override
        public Class<WatermarkOptions> optionsType() {
                return WatermarkOptions.class;
        }

        @Override
        public PdfOperation create(WatermarkOptions options) {
                WatermarkPositionStrategy shared = byPosition.get(options.position());
                Trace.flyweight("WatermarkOperationProvider.create", shared);
                return new WatermarkOperation(engine, storage, options, shared);
        }
}
