package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.operation.options.EncryptOptions;
import edu.neu.patternpdf.infrastructure.pdf.EncryptionSettings;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Pattern: Template Method - Role: ConcreteClass
 * Why: Supplies only the protect step. Encryption is applied when the base
 * class saves the document, so
 * loading, saving and closing are inherited unchanged.
 */
public class EncryptOperation extends AbstractPdfOperation {

    public static final String TYPE = "encrypt";

    private final EncryptOptions options;

    public EncryptOperation(PdfEngine engine, FileStorage storage, EncryptOptions options) {
        super(engine, storage);
        this.options = options;
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    protected void validateInputs(OperationContext ctx) {
        super.validateInputs(ctx);
        if (ctx.inputs().size() != 1) {
            throw new OperationException("Encrypt works on exactly one PDF");
        }
    }

    @Override
    protected List<PDDocument> process(List<PDDocument> docs, OperationContext ctx) {
        PDDocument doc = docs.get(0);
        String owner = options.hasOwnerPassword() ? options.ownerPassword() : UUID.randomUUID().toString();
        engine.encrypt(doc, new EncryptionSettings(options.userPassword(), owner, options.allowPrinting(),
                options.allowCopying()));
        return List.of(doc);
    }
}
