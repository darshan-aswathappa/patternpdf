package edu.neu.patternpdf.domain.trace;

import edu.neu.patternpdf.domain.event.JobEvent.PatternTraced;
import edu.neu.patternpdf.domain.event.JobEventPublisher;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Owns the trace of each demo job: numbers its steps, publishes each as a {@link PatternTraced} event (so it
 * reaches the browser through the same Observer stream as progress) and keeps them so a viewer that connects late
 * can replay them. Only the most recent jobs are kept.
 */
@Component
public class TraceHub {

    static final int DEFAULT_MAX_JOBS = 100;

    private final JobEventPublisher events;
    private final Map<UUID, JobTrace> traces;

    @Autowired
    public TraceHub(JobEventPublisher events) {
        this(events, DEFAULT_MAX_JOBS);
    }

    TraceHub(JobEventPublisher events, int maxJobs) {
        this.events = events;
        this.traces = Collections.synchronizedMap(new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, JobTrace> eldest) {
                return size() > maxJobs;
            }
        });
    }

    /**
     * Gives the steps buffered by {@link Trace#begin()} to the job, and sends later ones from this thread to it
     * too.
     *
     * @return false when this thread is not recording a demo request
     */
    public boolean attach(UUID jobId) {
        Trace.Recording recording = Trace.recording();
        if (recording == null) {
            return false;
        }
        JobTrace trace = new JobTrace(jobId);
        traces.put(jobId, trace);
        recording.redirectTo(trace);
        return true;
    }

    /** Continues a job's trace on the calling thread (the worker), or does nothing if it is not traced. */
    public Trace.Scope bind(UUID jobId) {
        JobTrace trace = traces.get(jobId);
        return trace == null ? () -> { } : Trace.open(trace);
    }

    /** The steps recorded so far for a job, in order. */
    public List<PatternTraced> steps(UUID jobId) {
        JobTrace trace = traces.get(jobId);
        return trace == null ? List.of() : trace.snapshot();
    }

    private final class JobTrace implements Trace.Sink {

        private final UUID jobId;
        private final List<PatternTraced> steps = new ArrayList<>();

        private JobTrace(UUID jobId) {
            this.jobId = jobId;
        }

        @Override
        public void accept(Trace.Step step) {
            PatternTraced event;
            synchronized (this) {
                event = new PatternTraced(jobId, steps.size() + 1, step.pattern().id(), step.role(), step.site(),
                        step.detail(), step.thread(), step.atMillis());
                steps.add(event);
            }
            events.publish(event);
        }

        private synchronized List<PatternTraced> snapshot() {
            return List.copyOf(steps);
        }
    }
}
