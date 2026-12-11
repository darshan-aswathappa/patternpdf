package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.StripMetadataOperation;
import edu.neu.patternpdf.domain.operation.options.MetadataOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the Strip Metadata tool and builds
 * {@link StripMetadataOperation}s.
 */
@Component
public class StripMetadataOperationProvider implements OperationProvider<MetadataOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(StripMetadataOperation.TYPE, "Strip Metadata",
            "Remove document properties, XMP, annotations, attachments and JavaScript for a clean copy.",
            ToolDescriptor.InputKind.PDF, 1, 1, List.of());

    private final PdfEngine engine;
    private final FileStorage storage;

    public StripMetadataOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<MetadataOptions> optionsType() {
        return MetadataOptions.class;
    }

    @Override
    public PdfOperation create(MetadataOptions options) {
        return new StripMetadataOperation(engine, storage);
    }
}
