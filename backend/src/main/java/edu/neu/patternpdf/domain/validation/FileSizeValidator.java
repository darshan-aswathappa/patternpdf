package edu.neu.patternpdf.domain.validation;

/**
 * Pattern: Chain of Responsibility — Role: ConcreteHandler
 * Why: Rejects empty files and files over the configured per-file limit.
 */
public class FileSizeValidator extends UploadValidator {

    private static final long MB = 1024L * 1024L;

    private final long maxBytes;

    public FileSizeValidator(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    @Override
    protected void check(UploadCandidate candidate) {
        if (candidate.size() == 0) {
            throw reject(candidate, "file is empty");
        }
        if (candidate.size() > maxBytes) {
            throw reject(candidate, "file is larger than the " + (maxBytes / MB) + " MB limit");
        }
    }

    @Override
    public String name() {
        return "file-size";
    }
}
