package edu.neu.patternpdf.domain.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import edu.neu.patternpdf.domain.job.JobService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The two domain observers: history (job row) and metrics. */
class ListenersTest {

    private final UUID jobId = UUID.randomUUID();

    @Test
    void historyListenerRecordsProgressAndTheRunningStep() {
        JobService jobs = mock(JobService.class);
        new JobHistoryListener(jobs).onEvent(new JobEvent.JobProgress(jobId, 40, 2, 4, "watermark"));
        verify(jobs).reportProgress(jobId, 40, 2, 4, "watermark");
    }

    @Test
    void historyListenerLeavesLifecycleEventsToTheJobService() {
        JobService jobs = mock(JobService.class);
        JobHistoryListener listener = new JobHistoryListener(jobs);
        listener.onEvent(new JobEvent.JobStarted(jobId, "merge"));
        listener.onEvent(new JobEvent.JobCompleted(jobId, List.of()));
        listener.onEvent(new JobEvent.JobFailed(jobId, "x"));
        verifyNoInteractions(jobs);
    }

    @Test
    void metricsListenerCountsStartsOutcomesAndSteps() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MetricsListener listener = new MetricsListener(registry);
        listener.onEvent(new JobEvent.JobStarted(jobId, "pipeline"));
        listener.onEvent(new JobEvent.JobProgress(jobId, 50, 1, 2, "merge"));
        listener.onEvent(new JobEvent.StepCompleted(jobId, 1, 2, "merge"));
        listener.onEvent(new JobEvent.JobCompleted(jobId, List.of()));
        listener.onEvent(new JobEvent.JobFailed(UUID.randomUUID(), "x"));
        listener.onEvent(new JobEvent.JobFailed(UUID.randomUUID(), "y"));

        assertThat(registry.counter(MetricsListener.JOBS_STARTED, "type", "pipeline").count()).isEqualTo(1);
        assertThat(registry.counter(MetricsListener.STEPS_COMPLETED, "type", "merge").count()).isEqualTo(1);
        assertThat(registry.counter(MetricsListener.JOBS_FINISHED, "outcome", "completed").count()).isEqualTo(1);
        assertThat(registry.counter(MetricsListener.JOBS_FINISHED, "outcome", "failed").count()).isEqualTo(2);
    }
}
