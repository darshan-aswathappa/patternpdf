package edu.neu.patternpdf.domain.decorator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.operation.OperationCancelledException;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import edu.neu.patternpdf.infrastructure.storage.StorageException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class OperationDecoratorTest {

    private final OperationContext ctx = new OperationContext(List.of(), new MergeOptions(), "client", null);
    private final OperationResult ok = new OperationResult(List.of());

    /** Fake operation that plays back a script of outcomes, one per call. */
    private static final class Scripted implements PdfOperation {
        final Deque<Supplier<OperationResult>> script = new ArrayDeque<>();
        int calls;

        @Override
        public String type() {
            return "fake";
        }

        @Override
        public OperationResult apply(OperationContext context) {
            calls++;
            return script.removeFirst().get();
        }
    }

    private static Supplier<OperationResult> failWith(RuntimeException e) {
        return () -> {
            throw e;
        };
    }

    @Test
    void decoratorsKeepTheTypeAndPassResultsThrough() {
        Scripted op = new Scripted();
        op.script.add(() -> ok);
        PdfOperation logged = new LoggingOperationDecorator(op);
        assertThat(logged.type()).isEqualTo("fake");
        assertThat(logged.apply(ctx)).isSameAs(ok);
    }

    @Test
    void loggingRethrowsFailures() {
        Scripted op = new Scripted();
        op.script.add(failWith(new OperationException("bad input")));
        assertThatThrownBy(() -> new LoggingOperationDecorator(op).apply(ctx)).hasMessage("bad input");
    }

    @Test
    void timingReportsTheDurationEvenWhenTheOperationFails() {
        List<String> recorded = new ArrayList<>();
        long[] clock = {1_000_000L};
        Scripted op = new Scripted();
        op.script.add(() -> {
            clock[0] += 42_000_000L;
            return ok;
        });
        op.script.add(failWith(new OperationException("nope")));
        TimingOperationDecorator timed = new TimingOperationDecorator(op,
                (type, took) -> recorded.add(type + ":" + took.toMillis()), () -> clock[0]);
        timed.apply(ctx);
        assertThatThrownBy(() -> timed.apply(ctx)).isInstanceOf(OperationException.class);
        assertThat(recorded).containsExactly("fake:42", "fake:0");
    }

    @Test
    void retryRepeatsTransientFailuresWithGrowingBackoff() {
        Scripted op = new Scripted();
        op.script.add(failWith(new StorageException("disk busy")));
        op.script.add(failWith(new UncheckedIOException(new IOException("reset"))));
        op.script.add(() -> ok);
        List<Duration> waits = new ArrayList<>();
        RetryOperationDecorator retry = new RetryOperationDecorator(op, 3, Duration.ofMillis(100), waits::add);
        assertThat(retry.apply(ctx)).isSameAs(ok);
        assertThat(op.calls).isEqualTo(3);
        assertThat(waits).containsExactly(Duration.ofMillis(100), Duration.ofMillis(200));
    }

    @Test
    void retryGivesUpAfterMaxAttempts() {
        Scripted op = new Scripted();
        for (int i = 0; i < 3; i++) {
            op.script.add(failWith(new StorageException("still down")));
        }
        RetryOperationDecorator retry = new RetryOperationDecorator(op, 2, Duration.ZERO, d -> { });
        assertThatThrownBy(() -> retry.apply(ctx)).isInstanceOf(StorageException.class);
        assertThat(op.calls).isEqualTo(2);
    }

    @Test
    void retryNeverRepeatsPermanentFailures() {
        for (RuntimeException permanent : List.of(new OperationException("bad"),
                new PdfProcessingException("The password is incorrect", null), new OperationCancelledException())) {
            Scripted op = new Scripted();
            op.script.add(failWith(permanent));
            RetryOperationDecorator retry = new RetryOperationDecorator(op, 5, Duration.ZERO, d -> { });
            assertThatThrownBy(() -> retry.apply(ctx)).isSameAs(permanent);
            assertThat(op.calls).isEqualTo(1);
        }
    }

    @Test
    void retryStopsWhenInterruptedWhileWaiting() {
        Scripted op = new Scripted();
        op.script.add(failWith(new StorageException("busy")));
        RetryOperationDecorator retry = new RetryOperationDecorator(op, 3, Duration.ofSeconds(1), d -> {
            throw new InterruptedException();
        });
        try {
            assertThatThrownBy(() -> retry.apply(ctx)).isInstanceOf(OperationCancelledException.class);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void chainStacksDecoratorsOutermostFirst() {
        Scripted op = new Scripted();
        DecoratorChain chain = new DecoratorChain(List.of("logging", "timing", "retry"), 2, Duration.ZERO,
                (t, d) -> { });
        PdfOperation wrapped = chain.wrap(op, new MergeOptions());
        assertThat(wrapped).isInstanceOf(LoggingOperationDecorator.class);
        PdfOperation second = ((OperationDecorator) wrapped).delegate();
        assertThat(second).isInstanceOf(TimingOperationDecorator.class);
        PdfOperation third = ((OperationDecorator) second).delegate();
        assertThat(third).isInstanceOf(RetryOperationDecorator.class);
        assertThat(((OperationDecorator) third).delegate()).isSameAs(op);
    }

    @Test
    void chainCanBeReorderedOrEmptiedByConfiguration() {
        Scripted op = new Scripted();
        PdfOperation wrapped = new DecoratorChain(List.of("retry", "logging"), 2, Duration.ZERO, (t, d) -> { })
                .wrap(op, new MergeOptions());
        assertThat(wrapped).isInstanceOf(RetryOperationDecorator.class);
        assertThat(new DecoratorChain(List.of(), 1, Duration.ZERO, (t, d) -> { }).wrap(op, new MergeOptions()))
                .isSameAs(op);
    }

    @Test
    void chainRejectsUnknownDecorators() {
        assertThatThrownBy(() -> new DecoratorChain(List.of("logging", "telepathy"), 1, Duration.ZERO, (t, d) -> { }))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("telepathy");
    }
}
