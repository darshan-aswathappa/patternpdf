package edu.neu.patternpdf.domain.decorator;

import edu.neu.patternpdf.domain.operation.OperationCancelledException;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.storage.StorageException;
import java.io.UncheckedIOException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Decorator - Role: ConcreteDecorator
 * Why: Retries the wrapped operation when storage or I/O fails for a moment.
 * Bad input, a wrong password or a
 * cancellation are not transient, so they are never retried.
 */
public class RetryOperationDecorator extends OperationDecorator {

    private static final Logger LOG = LoggerFactory.getLogger(RetryOperationDecorator.class);

    /** Waits between attempts; replaced in tests. */
    @FunctionalInterface
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    private final int maxAttempts;
    private final Duration backoff;
    private final Sleeper sleeper;

    public RetryOperationDecorator(PdfOperation delegate, int maxAttempts, Duration backoff) {
        this(delegate, maxAttempts, backoff, d -> Thread.sleep(d.toMillis()));
    }

    RetryOperationDecorator(PdfOperation delegate, int maxAttempts, Duration backoff, Sleeper sleeper) {
        super(delegate);
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        this.maxAttempts = maxAttempts;
        this.backoff = backoff;
        this.sleeper = sleeper;
    }

    @Override
    public OperationResult apply(OperationContext context) {
        for (int attempt = 1;; attempt++) {
            try {
                Trace.step(Pattern.DECORATOR, "A wrapper", "RetryOperationDecorator.apply",
                        "Attempt " + attempt + " of " + maxAttempts + " on " + delegate.getClass().getSimpleName()
                                + ". If a storage hiccup happens, this layer tries again.");
                return delegate.apply(context);
            } catch (StorageException | UncheckedIOException e) {
                if (attempt >= maxAttempts) {
                    throw e;
                }
                LOG.warn("{} attempt {} of {} failed ({}); retrying", type(), attempt, maxAttempts, e.getMessage());
                pause(attempt);
            }
        }
    }

    private void pause(int attempt) {
        try {
            sleeper.sleep(backoff.multipliedBy(attempt));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OperationCancelledException();
        }
        if (Thread.currentThread().isInterrupted()) {
            throw new OperationCancelledException();
        }
    }
}
