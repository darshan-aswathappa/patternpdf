package edu.neu.patternpdf.domain.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SimpleJobEventPublisherTest {

    private final UUID jobId = UUID.randomUUID();
    private final JobEvent started = new JobEvent.JobStarted(jobId, "merge");

    @Test
    void notifiesEveryObserverInSubscriptionOrder() {
        List<String> seen = new ArrayList<>();
        SimpleJobEventPublisher publisher = new SimpleJobEventPublisher(List.of(e -> seen.add("a:" + e.name())));
        publisher.subscribe(e -> seen.add("b:" + e.name()));
        publisher.publish(started);
        assertThat(seen).containsExactly("a:started", "b:started");
    }

    @Test
    void unsubscribedObserversHearNothingMore() {
        List<JobEvent> seen = new ArrayList<>();
        JobEventListener listener = seen::add;
        SimpleJobEventPublisher publisher = new SimpleJobEventPublisher(List.of());
        publisher.subscribe(listener);
        publisher.subscribe(listener);
        publisher.publish(started);
        publisher.unsubscribe(listener);
        publisher.publish(new JobEvent.JobCancelled(jobId));
        assertThat(seen).containsExactly(started);
    }

    @Test
    void aFailingObserverDoesNotStopTheOthers() {
        List<JobEvent> seen = new ArrayList<>();
        SimpleJobEventPublisher publisher = new SimpleJobEventPublisher(List.of(
                e -> {
                    throw new IllegalStateException("browser went away");
                },
                seen::add));
        publisher.publish(started);
        assertThat(seen).containsExactly(started);
    }

    @Test
    void onlyFinishingEventsAreTerminal() {
        assertThat(started.terminal()).isFalse();
        assertThat(new JobEvent.JobProgress(jobId, 5, null, null, null).terminal()).isFalse();
        assertThat(new JobEvent.StepCompleted(jobId, 1, 2, "merge").terminal()).isFalse();
        assertThat(new JobEvent.JobCompleted(jobId, List.of()).terminal()).isTrue();
        assertThat(new JobEvent.JobFailed(jobId, "x").terminal()).isTrue();
        assertThat(new JobEvent.JobCancelled(jobId).terminal()).isTrue();
    }
}
