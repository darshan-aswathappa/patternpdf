package edu.neu.patternpdf.domain.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.SimpleJobEventPublisher;
import edu.neu.patternpdf.domain.operation.OperationCancelledException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventProgressReporterTest {

    private final UUID jobId = UUID.randomUUID();
    private final List<JobEvent> events = new ArrayList<>();
    private final EventProgressReporter reporter =
            new EventProgressReporter(jobId, new SimpleJobEventPublisher(List.of(events::add)));

    @Test
    void singleToolProgressHasNoStep() {
        reporter.report(15);
        reporter.report(80);
        assertThat(events).containsExactly(
                new JobEvent.JobProgress(jobId, 15, null, null, null),
                new JobEvent.JobProgress(jobId, 80, null, null, null));
    }

    @Test
    void pipelineProgressCarriesTheRunningStep() {
        reporter.stepStarted(1, 2, "merge");
        reporter.report(40);
        reporter.stepCompleted(1, 2, "merge");
        reporter.stepStarted(2, 2, "compress");
        reporter.report(75);
        assertThat(events).containsExactly(
                new JobEvent.JobProgress(jobId, 0, 1, 2, "merge"),
                new JobEvent.JobProgress(jobId, 40, 1, 2, "merge"),
                new JobEvent.StepCompleted(jobId, 1, 2, "merge"),
                new JobEvent.JobProgress(jobId, 40, 2, 2, "compress"),
                new JobEvent.JobProgress(jobId, 75, 2, 2, "compress"));
    }

    @Test
    void progressNeverGoesBackwards() {
        reporter.report(60);
        reporter.report(30);
        assertThat(events).extracting(e -> ((JobEvent.JobProgress) e).percent()).containsExactly(60, 60);
    }

    @Test
    void stepsOfANestedPipelineDoNotReplaceTheOuterStep() {
        reporter.stepStarted(2, 3, "pipeline");
        reporter.stepStarted(1, 2, "rotate");
        reporter.stepCompleted(1, 2, "rotate");
        reporter.stepCompleted(2, 3, "pipeline");
        assertThat(events).containsExactly(
                new JobEvent.JobProgress(jobId, 0, 2, 3, "pipeline"),
                new JobEvent.StepCompleted(jobId, 2, 3, "pipeline"));
    }

    @Test
    void reportingIsACancellationCheckpoint() {
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> reporter.report(10)).isInstanceOf(OperationCancelledException.class);
        } finally {
            Thread.interrupted();
        }
        assertThat(events).isEmpty();
    }
}
