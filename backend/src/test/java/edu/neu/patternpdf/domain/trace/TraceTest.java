package edu.neu.patternpdf.domain.trace;

import static org.assertj.core.api.Assertions.assertThat;

import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.JobEvent.PatternTraced;
import edu.neu.patternpdf.domain.event.SimpleJobEventPublisher;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TraceTest {

    private final List<JobEvent> published = new ArrayList<>();
    private final SimpleJobEventPublisher publisher = new SimpleJobEventPublisher(List.of(published::add));
    private final TraceHub hub = new TraceHub(publisher);
    private final UUID jobId = UUID.randomUUID();

    @Test
    void stepsAreIgnoredWhenNothingIsRecording() {
        assertThat(Trace.active()).isFalse();
        Trace.step(Pattern.FACADE, "Facade", "PdfFacade.submitJob", "nobody is listening");
        assertThat(published).isEmpty();
    }

    @Test
    void stepsBeforeTheJobExistsAreBufferedAndFlushedInOrderWhenAttached() {
        try (Trace.Scope ignored = Trace.begin()) {
            assertThat(Trace.active()).isTrue();
            Trace.step(Pattern.FACADE, "Facade", "PdfFacade.submitJob", "first");
            Trace.step(Pattern.FACTORY, "Creator", "OperationFactory.create", "second");
            assertThat(hub.attach(jobId)).isTrue();
            Trace.step(Pattern.COMMAND, "Command", "OperationCommand", "third");
        }
        assertThat(traced()).extracting(PatternTraced::detail).containsExactly("first", "second", "third");
        assertThat(traced()).extracting(PatternTraced::seq).containsExactly(1, 2, 3);
        assertThat(traced()).extracting(PatternTraced::pattern).containsExactly("facade", "factory", "command");
        assertThat(traced()).allMatch(step -> step.jobId().equals(jobId));
    }

    @Test
    void theHubKeepsTheStepsSoALateViewerCanReplayThem() {
        try (Trace.Scope ignored = Trace.begin()) {
            hub.attach(jobId);
            Trace.step(Pattern.STATE, "Context", "Job.queue", "QUEUED");
        }
        assertThat(hub.steps(jobId)).extracting(PatternTraced::pattern).containsExactly("state");
        assertThat(hub.steps(UUID.randomUUID())).isEmpty();
    }

    @Test
    void aWorkerThreadContinuesTheSameNumberingOnceItBindsTheJob() throws Exception {
        try (Trace.Scope ignored = Trace.begin()) {
            hub.attach(jobId);
            Trace.step(Pattern.FACADE, "Facade", "PdfFacade.submitJob", "request thread");
        }
        Thread worker = new Thread(() -> {
            try (Trace.Scope ignored = hub.bind(jobId)) {
                Trace.step(Pattern.COMMAND, "Invoker", "JobExecutor.run", "worker thread");
            }
        }, "job-worker");
        worker.start();
        worker.join();
        assertThat(traced()).extracting(PatternTraced::seq).containsExactly(1, 2);
        assertThat(traced().get(1).thread()).isEqualTo("job-worker");
    }

    @Test
    void bindingAJobThatIsNotTracedRecordsNothing() {
        try (Trace.Scope ignored = hub.bind(UUID.randomUUID())) {
            assertThat(Trace.active()).isFalse();
            Trace.step(Pattern.COMMAND, "Invoker", "JobExecutor.run", "ignored");
        }
        assertThat(published).isEmpty();
    }

    @Test
    void closingAScopeRestoresWhatWasRecordingBefore() {
        try (Trace.Scope outer = Trace.begin()) {
            try (Trace.Scope inner = Trace.begin()) {
                assertThat(Trace.active()).isTrue();
            }
            assertThat(Trace.active()).isTrue();
        }
        assertThat(Trace.active()).isFalse();
    }

    @Test
    void attachingWithoutARecordingDoesNothing() {
        assertThat(hub.attach(jobId)).isFalse();
        assertThat(hub.steps(jobId)).isEmpty();
    }

    @Test
    void theHubForgetsTheOldestJobsSoMemoryStaysBounded() {
        TraceHub small = new TraceHub(publisher, 2);
        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        for (UUID id : ids) {
            try (Trace.Scope ignored = Trace.begin()) {
                small.attach(id);
                Trace.step(Pattern.STATE, "Context", "Job.queue", "x");
            }
        }
        assertThat(small.steps(ids.get(0))).isEmpty();
        assertThat(small.steps(ids.get(1))).hasSize(1);
        assertThat(small.steps(ids.get(2))).hasSize(1);
    }

    @Test
    void theObserverStepIsRecordedWhenATracedJobPublishesAnEvent() {
        try (Trace.Scope ignored = Trace.begin()) {
            hub.attach(jobId);
            publisher.publish(new JobEvent.JobStarted(jobId, "merge"));
        }
        assertThat(traced()).extracting(PatternTraced::pattern).containsExactly("observer");
        assertThat(traced().get(0).detail()).contains("started");
    }

    @Test
    void progressEventsAndTraceEventsThemselvesAreNotTraced() {
        try (Trace.Scope ignored = Trace.begin()) {
            hub.attach(jobId);
            publisher.publish(new JobEvent.JobProgress(jobId, 40, null, null, null));
        }
        assertThat(traced()).isEmpty();
    }

    private List<PatternTraced> traced() {
        return published.stream().filter(PatternTraced.class::isInstance).map(PatternTraced.class::cast).toList();
    }
}
