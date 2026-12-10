package edu.neu.patternpdf.api.sse;

import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.JobEventListener;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Pattern: Observer - Role: ConcreteObserver
 * Why: Forwards each {@link JobEvent} to the browsers watching that job as a
 * Server-Sent Event, replacing
 * Phase 1 polling. It lives in the web layer (it needs {@link SseEmitter})
 * while the subject stays in the domain.
 */
@Component
public class SseJobEventListener implements JobEventListener {

    /** SSE event name of the full job snapshot sent when a stream opens. */
    public static final String SNAPSHOT = "snapshot";
    private static final Logger LOG = LoggerFactory.getLogger(SseJobEventListener.class);

    private final Map<UUID, Set<SseEmitter>> watchers = new ConcurrentHashMap<>();
    private final LongFunction<SseEmitter> emitters;
    private final long timeoutMillis;

    @Autowired
    public SseJobEventListener(@Value("${patternpdf.sse.timeout:30m}") Duration timeout) {
        this(SseEmitter::new, timeout);
    }

    SseJobEventListener(LongFunction<SseEmitter> emitters, Duration timeout) {
        this.emitters = emitters;
        this.timeoutMillis = timeout.toMillis();
    }

    /**
     * Opens a stream for a job. Register before reading the snapshot, so no event
     * can fall in between.
     */
    public SseEmitter open(UUID jobId) {
        SseEmitter emitter = emitters.apply(timeoutMillis);
        watchers.computeIfAbsent(jobId, id -> ConcurrentHashMap.newKeySet()).add(emitter);
        Runnable remove = () -> remove(jobId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());
        return emitter;
    }

    /**
     * Sends the current state of the job; closes the stream at once if the job is
     * already over.
     */
    public void sendSnapshot(UUID jobId, SseEmitter emitter, Object snapshot, boolean terminal) {
        if (send(emitter, SNAPSHOT, snapshot) && !terminal) {
            return;
        }
        remove(jobId, emitter);
        emitter.complete();
    }

    @Override
    public void onEvent(JobEvent event) {
        Set<SseEmitter> targets = watchers.get(event.jobId());
        if (targets == null) {
            return;
        }
        for (SseEmitter emitter : targets) {
            if (!send(emitter, event.name(), event)) {
                remove(event.jobId(), emitter);
            }
        }
        if (event.terminal()) {
            Set<SseEmitter> done = watchers.remove(event.jobId());
            if (done != null) {
                done.forEach(SseEmitter::complete);
            }
        }
    }

    int watcherCount(UUID jobId) {
        Set<SseEmitter> set = watchers.get(jobId);
        return set == null ? 0 : set.size();
    }

    private boolean send(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
            return true;
        } catch (IOException | IllegalStateException e) {
            LOG.debug("Dropping SSE watcher: {}", e.getMessage());
            return false;
        }
    }

    private void remove(UUID jobId, SseEmitter emitter) {
        watchers.computeIfPresent(jobId, (id, set) -> {
            set.remove(emitter);
            return set.isEmpty() ? null : set;
        });
    }
}
