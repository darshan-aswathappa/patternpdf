package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.ScanMetadataOperation;
import edu.neu.patternpdf.domain.operation.options.MetadataOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the Privacy Scan tool and builds
 * {@link ScanMetadataOperation}s.
 */
@Component
public class ScanMetadataOperationProvider implements OperationProvider<MetadataOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(ScanMetadataOperation.TYPE, "Privacy Scan",
            "Report the hidden data in a PDF (author, XMP, annotations, attachments, JavaScript) as a text file.",
            ToolDescriptor.InputKind.PDF, 1, 1, List.of(),
            ToolDescriptor.OutputKind.TEXT);

    private final PdfEngine engine;
    private final FileStorage storage;

    public ScanMetadataOperationProvider(PdfEngine engine, FileStorage storage) {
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
        return new ScanMetadataOperation(engine, storage);
    }
}
