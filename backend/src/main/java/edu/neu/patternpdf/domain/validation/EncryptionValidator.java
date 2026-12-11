package edu.neu.patternpdf.domain.validation;

import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;

/**
 * Pattern: Chain of Responsibility - Role: ConcreteHandler
 * Why: Password-protected PDFs cannot be processed by most tools, so they are
 * refused up front, unless the
 * upload is explicitly meant for the Remove Password tool.
 */
public class EncryptionValidator extends UploadValidator {

    private final PdfEngine engine;

    public EncryptionValidator(PdfEngine engine) {
        this.engine = engine;
    }

    @Override
    protected void check(UploadCandidate candidate) {
        if (candidate.isPdf() && !candidate.allowsEncrypted() && candidate.inspection(engine).encrypted()) {
            throw reject(candidate, "PDF is password protected or encrypted. Remove the password and try again");
        }
    }

    @Override
    public String name() {
        return "encryption";
    }
}
