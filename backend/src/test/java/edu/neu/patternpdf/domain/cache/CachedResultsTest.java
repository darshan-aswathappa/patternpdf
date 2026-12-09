package edu.neu.patternpdf.domain.cache;

import static org.assertj.core.api.Assertions.assertThat;

import edu.neu.patternpdf.domain.decorator.DecoratorChain;
import edu.neu.patternpdf.domain.job.Job;
import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.factory.OperationWrapper;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.domain.pipeline.Pipeline;
import edu.neu.patternpdf.domain.pipeline.PipelineFactory;
import edu.neu.patternpdf.infrastructure.pdf.PdfBoxEngine;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import edu.neu.patternpdf.support.TestFactories;
import edu.neu.patternpdf.support.TestPdfs;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Proxy + decorators wired through the factory, as in production, including inside pipelines. */
class CachedResultsTest {

    private final InMemoryFileStorage storage = new InMemoryFileStorage();
    private final ResultCache cache = new ResultCache(50, Duration.ofHours(1), Clock.systemUTC());
    private final DecoratorChain decorators = new DecoratorChain(List.of("logging", "timing", "retry"), 2,
            Duration.ZERO, (t, d) -> { });
    private final OperationWrapper wrapper = (op, options) -> new CachingOperationProxy(decorators.wrap(op, options),
            CacheKeys.fingerprint(op.type(), options), cache, storage);
    private final OperationFactory factory = new OperationFactory(
            TestFactories.allProviders(new PdfBoxEngine(), storage), TestFactories.binder(), wrapper);
    private final byte[] pdf = TestPdfs.withPages(2);

    private OperationContext ctx() {
        return new OperationContext(List.of(new InputFile(UUID.randomUUID(), storage.put(pdf), "doc.pdf",
                "application/pdf")), new MergeOptions(), "client", null);
    }

    @Test
    void theFactoryHandsOutAProxiedDecoratedOperation() {
        PdfOperation op = factory.create("rotate", Map.of("angle", 90)).operation();
        assertThat(op).isInstanceOf(CachingOperationProxy.class);
        assertThat(op.type()).isEqualTo("rotate");
        assertThat(op.apply(ctx()).cached()).isFalse();
        assertThat(factory.create("rotate", Map.of("angle", "90")).operation().apply(ctx()).cached())
                .as("string and number options bind to the same key").isTrue();
    }

    @Test
    void aPipelineIsCachedOnlyWhenEveryStepWas() {
        PipelineFactory pipelines = new PipelineFactory(factory, storage);
        Pipeline first = pipelines.builder().from(List.of(UUID.randomUUID()))
                .then("rotate", Map.of("angle", 90)).then("compress", Map.of()).build();
        assertThat(first.operation().apply(ctx()).cached()).isFalse();

        Pipeline same = pipelines.builder().from(List.of(UUID.randomUUID()))
                .then("rotate", Map.of("angle", 90)).then("compress", Map.of()).build();
        assertThat(same.operation().apply(ctx()).cached()).isTrue();

        Pipeline changedLastStep = pipelines.builder().from(List.of(UUID.randomUUID()))
                .then("rotate", Map.of("angle", 90)).then("compress", Map.of("level", "HEAVY")).build();
        assertThat(changedLastStep.operation().apply(ctx()).cached()).isFalse();
    }

    @Test
    void aJobRemembersThatItWasServedFromTheCache() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Job job = Job.queue("client", "rotate", Map.of(), List.of(UUID.randomUUID()), now);
        job.start(now);
        job.complete(List.of(UUID.randomUUID()), true, now);
        assertThat(job.isCached()).isTrue();

        Job fresh = Job.queue("client", "rotate", Map.of(), List.of(UUID.randomUUID()), now);
        fresh.start(now);
        fresh.complete(List.of(), now);
        assertThat(fresh.isCached()).isFalse();
    }
}
