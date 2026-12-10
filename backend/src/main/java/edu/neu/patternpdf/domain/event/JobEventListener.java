package edu.neu.patternpdf.domain.event;

/**
 * Pattern: Observer - Role: Observer
 * Why: Anything that reacts to job activity (live updates, history, metrics)
 * implements this one method and
 * subscribes to the {@link JobEventPublisher}. The code that runs jobs never
 * knows who is listening.
 */
@FunctionalInterface
public interface JobEventListener {

    void onEvent(JobEvent event);
}
