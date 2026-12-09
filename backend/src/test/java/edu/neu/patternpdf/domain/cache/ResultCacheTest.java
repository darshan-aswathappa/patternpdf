package edu.neu.patternpdf.domain.cache;

import static org.assertj.core.api.Assertions.assertThat;

import edu.neu.patternpdf.domain.file.FileMetadata;
import edu.neu.patternpdf.domain.operation.OutputArtifact;
import edu.neu.patternpdf.domain.operation.options.CompressOptions;
import edu.neu.patternpdf.domain.operation.options.RotateOptions;
import edu.neu.patternpdf.domain.operation.strategy.CompressionLevel;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResultCacheTest {

    private static final List<OutputArtifact> OUT = List.of(new OutputArtifact("k",
            new FileMetadata("a.pdf", "application/pdf", 1, 1, "x".repeat(64))));

    /** A clock the test can move. */
    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void evictsTheLeastRecentlyUsedEntry() {
        ResultCache cache = new ResultCache(2, Duration.ofHours(1), Clock.systemUTC());
        cache.put("a", OUT);
        cache.put("b", OUT);
        cache.get("a");
        cache.put("c", OUT);
        assertThat(cache.get("a")).isPresent();
        assertThat(cache.get("b")).isEmpty();
        assertThat(cache.get("c")).isPresent();
        assertThat(cache.size()).isEqualTo(2);
    }

    @Test
    void entriesExpire() {
        MutableClock clock = new MutableClock();
        ResultCache cache = new ResultCache(10, Duration.ofMinutes(5), clock);
        cache.put("a", OUT);
        clock.now = clock.now.plus(Duration.ofMinutes(4));
        assertThat(cache.get("a")).isPresent();
        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertThat(cache.get("a")).isEmpty();
        assertThat(cache.size()).isZero();
    }

    @Test
    void entriesHandBackTheirFilesWhenTheyLeave() {
        MutableClock clock = new MutableClock();
        List<String> removed = new ArrayList<>();
        ResultCache cache = new ResultCache(2, Duration.ofMinutes(5), clock,
                outputs -> outputs.forEach(o -> removed.add(o.storageKey())));
        List<OutputArtifact> one = List.of(new OutputArtifact("one", OUT.get(0).metadata()));
        List<OutputArtifact> two = List.of(new OutputArtifact("two", OUT.get(0).metadata()));
        List<OutputArtifact> three = List.of(new OutputArtifact("three", OUT.get(0).metadata()));
        cache.put("a", one);
        cache.put("a", two);
        assertThat(removed).as("replaced").containsExactly("one");
        cache.put("b", one);
        cache.put("c", three);
        assertThat(removed).as("least recently used").containsExactly("one", "two");
        cache.evict("c");
        assertThat(removed).as("evicted").endsWith("three");
        clock.now = clock.now.plus(Duration.ofMinutes(10));
        cache.put("d", OUT);
        assertThat(removed).as("expired").contains("one");
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void keysDependOnTypeOptionsAndInputOrder() {
        String rotate90 = CacheKeys.fingerprint("rotate", new RotateOptions(90, ""));
        assertThat(rotate90).isEqualTo(CacheKeys.fingerprint("rotate", new RotateOptions(90, "")));
        assertThat(rotate90).isNotEqualTo(CacheKeys.fingerprint("rotate", new RotateOptions(180, "")));
        assertThat(CacheKeys.fingerprint("compress", new CompressOptions(CompressionLevel.HEAVY)))
                .isNotEqualTo(CacheKeys.fingerprint("compress", new CompressOptions(CompressionLevel.LIGHT)));
        assertThat(CacheKeys.key(rotate90, List.of("h1", "h2"))).hasSize(64)
                .isNotEqualTo(CacheKeys.key(rotate90, List.of("h2", "h1")));
    }

    @Test
    void keysNeverContainSecretsInPlainText() {
        String fingerprint = CacheKeys.fingerprint("encrypt",
                new edu.neu.patternpdf.domain.operation.options.EncryptOptions("hunter2", null, true, true));
        assertThat(CacheKeys.key(fingerprint, List.of("h"))).doesNotContain("hunter2");
    }
}
