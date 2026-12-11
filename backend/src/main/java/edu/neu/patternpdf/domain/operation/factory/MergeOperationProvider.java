package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.MergeOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the merge tool and builds {@link MergeOperation}s.
 */
@Component
public class MergeOperationProvider implements OperationProvider<MergeOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(MergeOperation.TYPE, "Merge PDFs",
            "Combine several PDFs into one, in the order you choose.", ToolDescriptor.InputKind.PDF, 2, 50, List.of());

    private final PdfEngine engine;
    private final FileStorage storage;

    public MergeOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<MergeOptions> optionsType() {
        return MergeOptions.class;
    }

    @Override
    public PdfOperation create(MergeOptions options) {
        return new MergeOperation(engine, storage);
    }
}
