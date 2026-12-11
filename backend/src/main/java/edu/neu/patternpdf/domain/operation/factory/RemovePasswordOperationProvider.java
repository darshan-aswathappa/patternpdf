package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.RemovePasswordOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.RemovePasswordOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the remove-password tool, the only tool that accepts
 * password-protected uploads.
 */
@Component
public class RemovePasswordOperationProvider implements OperationProvider<RemovePasswordOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(RemovePasswordOperation.TYPE, "Remove Password",
            "Unlock a password-protected PDF so it opens without a password.", ToolDescriptor.InputKind.PROTECTED_PDF,
            1, 1,
            List.of(
                    OptionDescriptor.password("password", "Current password", false,
                            "Leave empty if the PDF opens without a password and only restricts permissions")));

    private final PdfEngine engine;
    private final FileStorage storage;

    public RemovePasswordOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<RemovePasswordOptions> optionsType() {
        return RemovePasswordOptions.class;
    }

    @Override
    public PdfOperation create(RemovePasswordOptions options) {
        return new RemovePasswordOperation(engine, storage, options);
    }
}
