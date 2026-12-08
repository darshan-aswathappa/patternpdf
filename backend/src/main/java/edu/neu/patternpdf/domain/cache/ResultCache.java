package edu.neu.patternpdf.domain.cache;

import edu.neu.patternpdf.domain.operation.OutputArtifact;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Bounded, in-memory map from cache key to the outputs an operation produced. The cache owns the files its
 * entries point to: whenever an entry leaves (least recently used, expired, replaced or evicted) the
 * {@code onRemove} callback is given its outputs so the files can be deleted. Thread-safe.
 */
public class ResultCache {

    private record Entry(List<OutputArtifact> outputs, Instant expiresAt) { }

    private final Map<String, Entry> entries;
    private final Duration ttl;
    private final Clock clock;
    private final Consumer<List<OutputArtifact>> onRemove;

    public ResultCache(int maxEntries, Duration ttl, Clock clock) {
        this(maxEntries, ttl, clock, outputs -> { });
    }

    public ResultCache(int maxEntries, Duration ttl, Clock clock, Consumer<List<OutputArtifact>> onRemove) {
        this.ttl = ttl;
        this.clock = clock;
        this.onRemove = onRemove;
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
                boolean full = size() > maxEntries;
                if (full) {
                    onRemove.accept(eldest.getValue().outputs());
                }
                return full;
            }
        };
    }

    public synchronized Optional<List<OutputArtifact>> get(String key) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (!clock.instant().isBefore(entry.expiresAt())) {
            evict(key);
            return Optional.empty();
        }
        return Optional.of(entry.outputs());
    }

    public synchronized void put(String key, List<OutputArtifact> outputs) {
        purgeExpired();
        Entry previous = entries.put(key, new Entry(List.copyOf(outputs), clock.instant().plus(ttl)));
        if (previous != null) {
            onRemove.accept(previous.outputs());
        }
    }

    public synchronized void evict(String key) {
        Entry removed = entries.remove(key);
        if (removed != null) {
            onRemove.accept(removed.outputs());
        }
    }

    private void purgeExpired() {
        Instant now = clock.instant();
        entries.entrySet().removeIf(e -> {
            boolean expired = !now.isBefore(e.getValue().expiresAt());
            if (expired) {
                onRemove.accept(e.getValue().outputs());
            }
            return expired;
        });
    }

    public synchronized int size() {
        return entries.size();
    }
}
