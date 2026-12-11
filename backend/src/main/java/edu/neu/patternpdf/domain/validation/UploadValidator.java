package edu.neu.patternpdf.domain.validation;

/**
 * Pattern: Chain of Responsibility - Role: Handler (abstract)
 * Why: Each upload check is independent. A handler either rejects with a
 * specific message or passes the
 * candidate to the next one. The order and set of handlers is wired in one
 * place ({@code ValidationConfig}).
 */
public abstract class UploadValidator {

    private UploadValidator next;

    /**
     * Links the next handler and returns it, so chains read
     * {@code a.linkWith(b).linkWith(c)}.
     */
    public final UploadValidator linkWith(UploadValidator nextValidator) {
        this.next = nextValidator;
        return nextValidator;
    }

    /** Runs this handler, then forwards to the rest of the chain. */
    public final void validate(UploadCandidate candidate) {
        check(candidate);
        if (next != null) {
            next.validate(candidate);
        }
    }

    /**
     * Throws {@link UploadRejectedException} via {@link #reject} when the candidate
     * fails this check.
     */
    protected abstract void check(UploadCandidate candidate);

    /** Short identifier reported in error responses. */
    public abstract String name();

    protected final UploadRejectedException reject(UploadCandidate candidate, String message) {
        return new UploadRejectedException(name(), candidate.originalName(), candidate.originalName() + ": " + message);
    }
}
