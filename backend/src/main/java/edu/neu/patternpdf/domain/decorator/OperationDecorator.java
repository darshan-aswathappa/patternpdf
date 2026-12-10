package edu.neu.patternpdf.domain.decorator;

import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import java.util.Objects;

/**
 * Pattern: Decorator - Role: Decorator (abstract)
 * Why: Wraps any {@link PdfOperation} and is one itself, so behavior can be
 * added around a tool, a pipeline
 * step or another decorator without touching operation classes. By default it
 * simply delegates.
 */
public abstract class OperationDecorator implements PdfOperation {

    protected final PdfOperation delegate;

    protected OperationDecorator(PdfOperation delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public String type() {
        return delegate.type();
    }

    @Override
    public OperationResult apply(OperationContext context) {
        return delegate.apply(context);
    }

    /** The wrapped operation (for tests and diagnostics). */
    public PdfOperation delegate() {
        return delegate;
    }
}
