package edu.neu.patternpdf.infrastructure.config;

import edu.neu.patternpdf.domain.cache.CacheKeys;
import edu.neu.patternpdf.domain.cache.CachingOperationProxy;
import edu.neu.patternpdf.domain.cache.ResultCache;
import edu.neu.patternpdf.domain.decorator.DecoratorChain;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.factory.OperationWrapper;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The one place that decides how operations are wrapped: the configured decorators around the real operation,
 * and the caching proxy outside them (a cache hit skips the work and its retries).
 */
@Configuration
public class OperationWrappingConfig {

    static final String DURATION_METRIC = "patternpdf.operation.duration";
    private static final Logger LOG = LoggerFactory.getLogger(OperationWrappingConfig.class);

    /** The cache deletes its own copies of outputs when an entry leaves it. */
    @Bean
    public ResultCache resultCache(OperationProperties properties, Clock clock, FileStorage storage) {
        OperationProperties.Cache cache = properties.cache();
        return new ResultCache(cache.maxEntries(), cache.ttl(), clock,
                outputs -> outputs.forEach(output -> deleteQuietly(storage, output.storageKey())));
    }

    private static void deleteQuietly(FileStorage storage, String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException e) {
            LOG.warn("Could not delete cached file {}", key, e);
        }
    }

    @Bean
    public OperationWrapper operationWrapper(OperationProperties properties, ResultCache cache, FileStorage storage,
                                             MeterRegistry registry) {
        DecoratorChain decorators = new DecoratorChain(properties.decorators(), properties.retry().maxAttempts(),
                properties.retry().backoff(), (type, took) -> registry.timer(DURATION_METRIC, "type", type).record(took));
        if (!properties.cache().enabled()) {
            return decorators;
        }
        return (operation, options) -> {
            PdfOperation decorated = decorators.wrap(operation, options);
            return new CachingOperationProxy(decorated, CacheKeys.fingerprint(operation.type(), options), cache,
                    storage);
        };
    }
}
