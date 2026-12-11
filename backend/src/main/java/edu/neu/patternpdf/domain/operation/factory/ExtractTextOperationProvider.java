package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.ExtractTextOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.ExtractTextOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the extract-text tool, whose output is plain text instead of a
 * PDF.
 */
@Component
public class ExtractTextOperationProvider implements OperationProvider<ExtractTextOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(ExtractTextOperation.TYPE, "Extract Text",
            "Save the text of a PDF as a plain .txt file.", ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(
                    OptionDescriptor.text("pages", "Pages", false, "Leave empty for all pages, or e.g. 1-3,5")),
            ToolDescriptor.OutputKind.TEXT);

    private final PdfEngine engine;
    private final FileStorage storage;

    public ExtractTextOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<ExtractTextOptions> optionsType() {
        return ExtractTextOptions.class;
    }

    @Override
    public PdfOperation create(ExtractTextOptions options) {
        return new ExtractTextOperation(engine, storage, options);
    }
}
