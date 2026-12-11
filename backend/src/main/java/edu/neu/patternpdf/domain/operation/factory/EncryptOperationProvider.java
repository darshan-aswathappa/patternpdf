package edu.neu.patternpdf.domain.operation.factory;

import static edu.neu.patternpdf.domain.operation.factory.OptionDescriptor.choice;

import edu.neu.patternpdf.domain.operation.EncryptOperation;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.EncryptOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory Method - Role: ConcreteCreator
 * Why: Registers the encrypt tool. Its passwords are PASSWORD options, so they
 * are never saved on the job.
 */
@Component
public class EncryptOperationProvider implements OperationProvider<EncryptOptions> {

    private static final ToolDescriptor DESCRIPTOR = new ToolDescriptor(EncryptOperation.TYPE, "Encrypt PDF",
            "Protect the PDF with a password (AES-256) and choose what readers may do.", ToolDescriptor.InputKind.PDF,
            1, 1,
            List.of(
                    OptionDescriptor.password("userPassword", "Password", true, "Needed to open the PDF"),
                    OptionDescriptor.password("ownerPassword", "Owner password", false,
                            "Unlocks full permissions. Leave empty to generate a random one"),
                    OptionDescriptor.select("allowPrinting", "Allow printing", "true",
                            choice("true", "Yes"), choice("false", "No")),
                    OptionDescriptor.select("allowCopying", "Allow copying text", "false",
                            choice("true", "Yes"), choice("false", "No"))),
            ToolDescriptor.OutputKind.PROTECTED_PDF);

    private final PdfEngine engine;
    private final FileStorage storage;

    public EncryptOperationProvider(PdfEngine engine, FileStorage storage) {
        this.engine = engine;
        this.storage = storage;
    }

    @Override
    public ToolDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Class<EncryptOptions> optionsType() {
        return EncryptOptions.class;
    }

    @Override
    public PdfOperation create(EncryptOptions options) {
        return new EncryptOperation(engine, storage, options);
    }
}
