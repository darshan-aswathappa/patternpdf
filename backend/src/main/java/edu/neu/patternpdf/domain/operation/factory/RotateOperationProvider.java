package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.RotateOperation;
import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the rotate tool and builds {@link RotateOperation}s.
 */
@Component
public class RotateOperationProvider implements OperationProvider<RotateOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(RotateOperation.TYPE, "Rotate PDF",
            "Rotate all or selected pages by 90, 180 or 270 degrees.", ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(
                    OptionDescriptor.select("angle", "Angle", "90",
                            choice("90", "90° clockwise"),
                            choice("180", "180°"),
                            choice("270", "90° counter-clockwise")),
                    OptionDescriptor.text("pages", "Pages", false, "Leave empty for all pages, or e.g. 1-3,5")));

    private final PdfEngine engine;
    private final FileStorage storage;

    public RotateOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<RotateOptions> optionsType() {
        return RotateOptions.class;
    }

    @Override
    public PdfOperation create(RotateOptions options) {
        return new RotateOperation(engine, storage, options);
    }
}
