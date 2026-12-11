package edu.neu.patternpdf.domain.validation;

/**
 * Pattern: Chain of Responsibility - Role: ConcreteHandler
 * Why: Rejects anything that is not, by its actual bytes, a PDF, JPG or PNG.
 */
public class FileTypeValidator extends UploadValidator {

    @Override
    protected void check(UploadCandidate candidate) {
        if (candidate.detectedType() == DetectedType.UNKNOWN) {
            throw reject(candidate, "unsupported file type. Only PDF, JPG and PNG files are accepted");
        }
    }

    @Override
    public String name() {
        return "file-type";
    }
}
