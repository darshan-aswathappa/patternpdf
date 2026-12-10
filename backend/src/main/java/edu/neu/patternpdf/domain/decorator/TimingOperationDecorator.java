package edu.neu.patternpdf.domain.decorator;

import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import java.time.Duration;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Decorator - Role: ConcreteDecorator
 * Why: Measures how long the wrapped operation takes, whether it succeeds or
 * fails, and hands the duration to a
 * sink (a log line and a Micrometer timer in production).
 */
public class TimingOperationDecorator extends OperationDecorator {

    private static final Logger LOG = LoggerFactory.getLogger(TimingOperationDecorator.class);

    private final LongSupplier nanoTime;
    private final BiConsumer<String, Duration> sink;

    public TimingOperationDecorator(PdfOperation delegate, BiConsumer<String, Duration> sink) {
        this(delegate, sink, System::nanoTime);
    }

    TimingOperationDecorator(PdfOperation delegate, BiConsumer<String, Duration> sink, LongSupplier nanoTime) {
        super(delegate);
        this.sink = sink;
        this.nanoTime = nanoTime;
    }

    @Override
    public OperationResult apply(OperationContext context) {
        Trace.step(Pattern.DECORATOR, "A wrapper", "TimingOperationDecorator.apply",
                "Starts a stopwatch, passes the call inward to " + delegate.getClass().getSimpleName()
                        + ", and records how long it took, even if it fails.");
        long start = nanoTime.getAsLong();
        try {
            return delegate.apply(context);
        } finally {
            Duration took = Duration.ofNanos(nanoTime.getAsLong() - start);
            LOG.info("{} took {} ms", type(), took.toMillis());
            sink.accept(type(), took);
        }
    }
}
