package edu.neu.patternpdf.api.sse;

import static org.assertj.core.api.Assertions.assertThat;

import edu.neu.patternpdf.domain.event.JobEvent;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter.DataWithMediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class SseJobEventListenerTest {

    /** Records what would be written to the browser. */
    static final class RecordingEmitter extends SseEmitter {
        final List<String> sent = new ArrayList<>();
        boolean completed;
        boolean broken;

        RecordingEmitter(Long timeout) {
            super(timeout);
        }

        @Override
        public void send(SseEventBuilder builder) throws IOException {
            if (broken) {
                throw new IOException("client gone");
            }
            Set<DataWithMediaType> parts = builder.build();
            StringBuilder text = new StringBuilder();
            for (DataWithMediaType part : parts) {
                text.append(part.getMediaType() == null || MediaType.TEXT_PLAIN.equals(part.getMediaType())
                        ? part.getData() : "<" + part.getData() + ">");
            }
            sent.add(text.toString());
        }

        @Override
        public void complete() {
            completed = true;
        }
    }

    private final List<RecordingEmitter> created = new ArrayList<>();
    private final SseJobEventListener listener = new SseJobEventListener(timeout -> {
        RecordingEmitter emitter = new RecordingEmitter(timeout);
        created.add(emitter);
        return emitter;
    }, Duration.ofMinutes(1));
    private final UUID jobId = UUID.randomUUID();

    @Test
    void forwardsEventsForTheWatchedJobOnly() {
        RecordingEmitter emitter = (RecordingEmitter) listener.open(jobId);
        listener.onEvent(new JobEvent.JobProgress(jobId, 30, null, null, null));
        listener.onEvent(new JobEvent.JobProgress(UUID.randomUUID(), 99, null, null, null));
        assertThat(emitter.sent).hasSize(1);
        assertThat(emitter.sent.get(0)).contains("event:progress").contains("percent=30");
    }

    @Test
    void terminalEventsCloseEveryStreamForThatJob() {
        RecordingEmitter first = (RecordingEmitter) listener.open(jobId);
        RecordingEmitter second = (RecordingEmitter) listener.open(jobId);
        listener.onEvent(new JobEvent.JobCompleted(jobId, List.of()));
        assertThat(first.completed).isTrue();
        assertThat(second.completed).isTrue();
        assertThat(first.sent.get(0)).contains("event:completed");
        assertThat(listener.watcherCount(jobId)).isZero();
    }

    @Test
    void snapshotOfAFinishedJobIsSentAndTheStreamCloses() {
        RecordingEmitter emitter = (RecordingEmitter) listener.open(jobId);
        listener.sendSnapshot(jobId, emitter, "job-dto", true);
        assertThat(emitter.sent).singleElement().asString().contains("event:snapshot");
        assertThat(emitter.completed).isTrue();
        assertThat(listener.watcherCount(jobId)).isZero();
    }

    @Test
    void snapshotOfARunningJobKeepsTheStreamOpen() {
        RecordingEmitter emitter = (RecordingEmitter) listener.open(jobId);
        listener.sendSnapshot(jobId, emitter, "job-dto", false);
        assertThat(emitter.completed).isFalse();
        assertThat(listener.watcherCount(jobId)).isEqualTo(1);
    }

    @Test
    void brokenConnectionsAreDropped() {
        RecordingEmitter emitter = (RecordingEmitter) listener.open(jobId);
        emitter.broken = true;
        listener.onEvent(new JobEvent.JobProgress(jobId, 10, null, null, null));
        assertThat(listener.watcherCount(jobId)).isZero();
    }
}
