package edu.neu.patternpdf.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** {@code patternpdf.operations.*}: which decorators wrap every operation, retry policy and result cache. */
@Validated
@ConfigurationProperties(prefix = "patternpdf.operations")
public record OperationProperties(
        @NotNull List<String> decorators,
        @Valid @NotNull Retry retry,
        @Valid @NotNull Cache cache) {

    /** Retry policy for transient storage / I/O failures. */
    public record Retry(@Min(1) int maxAttempts, @NotNull Duration backoff) { }

    /** Result cache settings. */
    public record Cache(boolean enabled, @Min(1) int maxEntries, @NotNull Duration ttl) { }
}
