package edu.neu.patternpdf.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Typed, validated view of the {@code patternpdf.*} configuration tree. */
@Validated
@ConfigurationProperties(prefix = "patternpdf")
public record PatternPdfProperties(
        @Valid @NotNull Storage storage,
        @Valid @NotNull Files files,
        @Valid @NotNull Upload upload,
        @Valid @NotNull Executor executor) {

    /** File storage backend settings. */
    public record Storage(@NotBlank String type, @NotBlank String localRoot) { }

    /** Lifetime of stored files. */
    public record Files(@NotNull Duration ttl) { }

    /** Upload validation limits. */
    public record Upload(@Min(1) long maxFileSizeBytes, @Min(1) int maxPages) { }

    /** Job thread-pool sizing. */
    public record Executor(@Min(1) int corePoolSize, @Min(1) int maxPoolSize, @Min(0) int queueCapacity) { }
}
