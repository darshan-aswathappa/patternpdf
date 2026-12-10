package edu.neu.patternpdf.domain.event;

import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Pattern: Observer - Role: ConcreteSubject
 * Why: Keeps the observer list and notifies each observer in turn, on the
 * publishing thread. A failing observer
 * is logged and skipped, so a broken browser connection can never fail a PDF
 * job. Every
 * {@link JobEventListener} bean is subscribed at start-up.
 */
@Component
public class SimpleJobEventPublisher implements JobEventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(SimpleJobEventPublisher.class);

    private final CopyOnWriteArrayList<JobEventListener> listeners = new CopyOnWriteArrayList<>();

    public SimpleJobEventPublisher(List<JobEventListener> initialListeners) {
        initialListeners.forEach(this::subscribe);
    }

    @Override
    public void subscribe(JobEventListener listener) {
        listeners.addIfAbsent(listener);
    }

    @Override
    public void unsubscribe(JobEventListener listener) {
        listeners.remove(listener);
    }

    @Override
    public void publish(JobEvent event) {
        traceNotification(event);
        for (JobEventListener listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                LOG.warn("Listener {} failed on {} for job {}", listener.getClass().getSimpleName(), event.name(),
                        event.jobId(), e);
            }
        }
    }

    /**
     * Demo trace: progress ticks and the trace steps themselves would drown out the
     * interesting notifications.
     */
    private void traceNotification(JobEvent event) {
        if (event instanceof JobEvent.PatternTraced || event instanceof JobEvent.JobProgress) {
            return;
        }
        String observers = listeners.stream().map(SimpleJobEventPublisher::describe)
                .collect(Collectors.joining(", "));
        Trace.step(Pattern.OBSERVER, "The announcer", "SimpleJobEventPublisher.publish",
                "Announces '" + event.name() + "' to " + listeners.size() + " listeners: " + observers
                        + ". The announcer does not know what any of them do with it.");
    }

    private static String describe(JobEventListener listener) {
        String name = listener.getClass().getSimpleName();
        return name.contains("$$Lambda") ? "a lambda observer" : name;
    }
}
