package edu.neu.patternpdf.domain.decorator;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.factory.OperationWrapper;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import java.time.Duration;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Stacks the decorators named in configuration around an operation, outermost first: with
 * {@code [logging, timing, retry]} a call goes logging → timing → retry → the real operation.
 * Unknown names fail at start-up, not at the first job.
 */
public final class DecoratorChain implements OperationWrapper {

    public static final String LOGGING = "logging";
    public static final String TIMING = "timing";
    public static final String RETRY = "retry";
    private static final List<String> KNOWN = List.of(LOGGING, TIMING, RETRY);

    private final List<String> outermostFirst;
    private final int retryAttempts;
    private final Duration retryBackoff;
    private final BiConsumer<String, Duration> timings;

    public DecoratorChain(List<String> outermostFirst, int retryAttempts, Duration retryBackoff,
                          BiConsumer<String, Duration> timings) {
        outermostFirst.stream().filter(name -> !KNOWN.contains(name)).findFirst().ifPresent(name -> {
            throw new IllegalArgumentException("Unknown operation decorator '" + name + "'; known: " + KNOWN);
        });
        this.outermostFirst = List.copyOf(outermostFirst);
        this.retryAttempts = retryAttempts;
        this.retryBackoff = retryBackoff;
        this.timings = timings;
    }

    @Override
    public PdfOperation wrap(PdfOperation operation, OperationOptions options) {
        PdfOperation wrapped = operation;
        for (int i = outermostFirst.size() - 1; i >= 0; i--) {
            wrapped = decorate(outermostFirst.get(i), wrapped);
        }
        Trace.step(Pattern.DECORATOR, "Adding the wrappers", "DecoratorChain.wrap",
                operation.getClass().getSimpleName() + " is wrapped in these layers, outside to inside: "
                        + String.join(", ", outermostFirst) + ". To the caller, each layer looks like the tool itself.");
        return wrapped;
    }

    private PdfOperation decorate(String name, PdfOperation inner) {
        return switch (name) {
            case LOGGING -> new LoggingOperationDecorator(inner);
            case TIMING -> new TimingOperationDecorator(inner, timings);
            case RETRY -> new RetryOperationDecorator(inner, retryAttempts, retryBackoff);
            default -> throw new IllegalStateException("Unknown decorator " + name);
        };
    }
}
