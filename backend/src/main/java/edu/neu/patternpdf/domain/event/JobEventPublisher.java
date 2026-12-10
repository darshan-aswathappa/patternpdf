package edu.neu.patternpdf.domain.event;

/**
 * Pattern: Observer - Role: Subject
 * Why: The job executor publishes what happens; observers subscribe and
 * unsubscribe on their own. Written by
 * hand rather than with Spring's {@code ApplicationEventPublisher}, so the
 * pattern is visible in the code.
 */
public interface JobEventPublisher {

    void subscribe(JobEventListener listener);

    void unsubscribe(JobEventListener listener);

    void publish(JobEvent event);
}
