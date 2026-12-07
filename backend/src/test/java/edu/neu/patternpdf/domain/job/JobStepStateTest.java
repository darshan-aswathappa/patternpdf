package edu.neu.patternpdf.domain.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Pipeline steps can only be recorded while the job is running. */
class JobStepStateTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static Job job() {
        return Job.queue("client", "pipeline", Map.of(), List.of(UUID.randomUUID()), NOW);
    }

    @Test
    void processingJobRecordsTheStep() {
        Job job = job();
        job.start(NOW);
        job.reportStep(2, 4, "watermark");
        assertThat(job.getCurrentStep()).isEqualTo(2);
        assertThat(job.getTotalSteps()).isEqualTo(4);
        assertThat(job.getStepType()).isEqualTo("watermark");
    }

    @Test
    void stepNumbersMustBeInRange() {
        Job job = job();
        job.start(NOW);
        assertThatThrownBy(() -> job.reportStep(5, 4, "x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> job.reportStep(0, 4, "x")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void otherStatesRefuseSteps() {
        Job queued = job();
        assertThatThrownBy(() -> queued.reportStep(1, 2, "x")).isInstanceOf(IllegalJobStateException.class)
                .hasMessage("Cannot report a step on a job that is queued");
        Job done = job();
        done.start(NOW);
        done.complete(List.of(), NOW);
        assertThatThrownBy(() -> done.reportStep(1, 2, "x")).isInstanceOf(IllegalJobStateException.class);
    }
}
