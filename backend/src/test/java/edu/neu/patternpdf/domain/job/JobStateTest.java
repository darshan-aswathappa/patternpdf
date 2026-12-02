package edu.neu.patternpdf.domain.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JobStateTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant T1 = T0.plusSeconds(5);

    private static Job queued() {
        return Job.queue("client", "merge", Map.of(), List.of(UUID.randomUUID()), T0);
    }

    private static Job processing() {
        Job job = queued();
        job.start(T0);
        return job;
    }

    private static Job completed() {
        Job job = processing();
        job.complete(List.of(UUID.randomUUID()), T1);
        return job;
    }

    private static Job failed() {
        Job job = processing();
        job.fail("boom", T1);
        return job;
    }

    private static Job cancelled() {
        Job job = queued();
        job.cancel(T1);
        return job;
    }

    @Test
    void newJobIsQueued() {
        Job job = queued();
        assertThat(job.getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(job.state()).isInstanceOf(QueuedState.class);
        assertThat(job.getProgress()).isZero();
    }

    // ---- QUEUED ----

    @Test
    void queuedStartsProcessing() {
        Job job = processing();
        assertThat(job.getStatus()).isEqualTo(JobStatus.PROCESSING);
        assertThat(job.getStartedAt()).isEqualTo(T0);
    }

    @Test
    void queuedCanBeCancelled() {
        Job job = cancelled();
        assertThat(job.getStatus()).isEqualTo(JobStatus.CANCELLED);
        assertThat(job.getFinishedAt()).isEqualTo(T1);
    }

    @Test
    void queuedCanFail() {
        Job job = queued();
        job.fail("busy", T1);
        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(job.getErrorMessage()).isEqualTo("busy");
    }

    @Test
    void queuedCannotCompleteOrReportProgress() {
        assertThatThrownBy(() -> queued().complete(List.of(), T1)).isInstanceOf(IllegalJobStateException.class);
        assertThatThrownBy(() -> queued().reportProgress(10)).isInstanceOf(IllegalJobStateException.class);
    }

    // ---- PROCESSING ----

    @Test
    void processingTracksMonotonicProgressBelow100() {
        Job job = processing();
        job.reportProgress(40);
        job.reportProgress(20);
        assertThat(job.getProgress()).isEqualTo(40);
        job.reportProgress(150);
        assertThat(job.getProgress()).isEqualTo(99);
    }

    @Test
    void processingCompletesWithOutputs() {
        UUID output = UUID.randomUUID();
        Job job = processing();
        job.complete(List.of(output), T1);
        assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
        assertThat(job.getOutputFileIds()).containsExactly(output);
        assertThat(job.getProgress()).isEqualTo(100);
        assertThat(job.getFinishedAt()).isEqualTo(T1);
    }

    @Test
    void processingCanFailOrBeCancelled() {
        assertThat(failed().getStatus()).isEqualTo(JobStatus.FAILED);
        Job job = processing();
        job.cancel(T1);
        assertThat(job.getStatus()).isEqualTo(JobStatus.CANCELLED);
    }

    @Test
    void processingCannotStartAgain() {
        assertThatThrownBy(() -> processing().start(T1))
                .isInstanceOf(IllegalJobStateException.class)
                .hasMessage("Cannot start a job that is processing");
    }

    // ---- COMPLETED ----

    @Test
    void completedRefusesCancelWithItsOwnMessage() {
        assertThatThrownBy(() -> completed().cancel(T1))
                .isInstanceOfSatisfying(IllegalJobStateException.class, e -> {
                    assertThat(e.getMessage()).isEqualTo(CompletedState.CANCEL_MESSAGE);
                    assertThat(e.status()).isEqualTo(JobStatus.COMPLETED);
                });
    }

    @Test
    void completedIsTerminalAndRerunnable() {
        Job job = completed();
        assertThat(job.state().isTerminal()).isTrue();
        assertThat(job.canRerun()).isTrue();
        assertThatThrownBy(() -> job.start(T1)).isInstanceOf(IllegalJobStateException.class);
        assertThatThrownBy(() -> job.fail("x", T1)).isInstanceOf(IllegalJobStateException.class);
        assertThatThrownBy(() -> job.complete(List.of(), T1)).isInstanceOf(IllegalJobStateException.class);
    }

    // ---- FAILED ----

    @Test
    void failedRefusesCancelButAllowsRerun() {
        Job job = failed();
        assertThat(job.getErrorMessage()).isEqualTo("boom");
        assertThat(job.canRerun()).isTrue();
        assertThat(job.state().isTerminal()).isTrue();
        assertThatThrownBy(() -> job.cancel(T1)).hasMessage(FailedState.CANCEL_MESSAGE);
    }

    // ---- CANCELLED ----

    @Test
    void cancelledDropsLateCompletionAndCannotRerun() {
        Job job = cancelled();
        assertThatThrownBy(() -> job.complete(List.of(UUID.randomUUID()), T1))
                .isInstanceOf(IllegalJobStateException.class);
        assertThatThrownBy(() -> job.cancel(T1)).hasMessage(CancelledState.CANCEL_MESSAGE);
        assertThatThrownBy(() -> job.start(T1)).isInstanceOf(IllegalJobStateException.class);
        assertThat(job.canRerun()).isFalse();
        assertThat(job.state().isTerminal()).isTrue();
        assertThat(job.getOutputFileIds()).isEmpty();
    }

    @Test
    void everyStatusMapsToMatchingState() {
        for (JobStatus status : JobStatus.values()) {
            assertThat(status.state().status()).isEqualTo(status);
        }
    }

    @Test
    void longErrorMessagesAreTruncated() {
        Job job = processing();
        job.fail("x".repeat(5000), T1);
        assertThat(job.getErrorMessage()).hasSize(2000);
    }
}
