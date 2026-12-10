package edu.neu.patternpdf.domain.event;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Pattern: Observer - Role: ConcreteObserver
 * Why: Counts jobs and pipeline steps for {@code /actuator/metrics} without the
 * executor knowing metrics
 * exist. Removing this class removes the metrics and changes nothing else.
 */
@Component
public class MetricsListener implements JobEventListener {

    static final String JOBS_STARTED = "patternpdf.jobs.started";
    static final String JOBS_FINISHED = "patternpdf.jobs.finished";
    static final String STEPS_COMPLETED = "patternpdf.pipeline.steps.completed";

    private final MeterRegistry registry;

    public MetricsListener(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void onEvent(JobEvent event) {
        switch (event) {
            case JobEvent.JobStarted started -> registry.counter(JOBS_STARTED, "type", started.type()).increment();
            case JobEvent.StepCompleted step ->
                registry.counter(STEPS_COMPLETED, "type", step.stepType()).increment();
            case JobEvent.JobCompleted completed -> finished("completed");
            case JobEvent.JobFailed failed -> finished("failed");
            case JobEvent.JobCancelled cancelled -> finished("cancelled");
            case JobEvent.JobProgress progress -> {
                // progress is too frequent to be a useful counter
            }
            case JobEvent.PatternTraced traced -> {
                // demo trace steps are not job activity
            }
        }
    }

    private void finished(String outcome) {
        registry.counter(JOBS_FINISHED, "outcome", outcome).increment();
    }
}
