package edu.neu.patternpdf.domain.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Re-run is legal only once a job is completed or failed; each state answers for itself. */
class JobRerunStateTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static Job queued() {
        return Job.queue("client", "rotate", Map.of(), List.of(UUID.randomUUID()), NOW);
    }

    private static Job processing() {
        Job job = queued();
        job.start(NOW);
        return job;
    }

    @Test
    void completedAndFailedJobsMayBeRerun() {
        Job completed = processing();
        completed.complete(List.of(), NOW);
        Job failed = processing();
        failed.fail("boom", NOW);
        assertThatCode(completed::checkRerun).doesNotThrowAnyException();
        assertThatCode(failed::checkRerun).doesNotThrowAnyException();
    }

    @Test
    void otherStatesRefuseWithTheirOwnMessage() {
        assertThatThrownBy(() -> queued().checkRerun()).isInstanceOf(IllegalJobStateException.class)
                .hasMessage("Cannot re-run a job that is queued");
        assertThatThrownBy(() -> processing().checkRerun()).isInstanceOf(IllegalJobStateException.class)
                .hasMessage("Cannot re-run a job that is processing");
        Job cancelled = queued();
        cancelled.cancel(NOW);
        assertThatThrownBy(cancelled::checkRerun).isInstanceOfSatisfying(IllegalJobStateException.class,
                e -> assertThat(e.status()).isEqualTo(JobStatus.CANCELLED));
    }

    @Test
    void aRerunRemembersWhichJobItRepeats() {
        UUID original = UUID.randomUUID();
        Job rerun = Job.queue("client", "rotate", Map.of(), List.of(UUID.randomUUID()), original, NOW);
        assertThat(rerun.getRerunOf()).isEqualTo(original);
        assertThat(queued().getRerunOf()).isNull();
    }
}
