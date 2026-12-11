package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.OrganizeOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.OrganizeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the organize tool. Its options come from the visual page
 * organizer, so the descriptor's single text
 * field is only a fallback for the generic form.
 */
@Component
public class OrganizeOperationProvider implements OperationProvider<OrganizeOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(OrganizeOperation.TYPE, "Organize Pages",
            "Reorder, rotate and delete pages, then apply the result as a new PDF.", ToolDescriptor.InputKind.PDF, 1, 1,
            List.of(OptionDescriptor.text("plan", "Page plan", true,
                    "Pages in their new order, each with an optional rotation, e.g. 3:90,1,2. Omitted pages are deleted.")));

    private final PdfEngine engine;
    private final FileStorage storage;

    public OrganizeOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<OrganizeOptions> optionsType() {
        return OrganizeOptions.class;
    }

    @Override
    public PdfOperation create(OrganizeOptions options) {
        return new OrganizeOperation(engine, storage, options);
    }
}
