package edu.neu.patternpdf.domain.job;

import java.time.Instant;

/**
 * Pattern: State - Role: ConcreteState
 * Why: Terminal. A worker that finishes after the user cancelled is refused
 * here, so late results are dropped.
 */
final class CancelledState extends AbstractJobState {

    static final String CANCEL_MESSAGE = "Job is already cancelled";

    @Override
    public JobStatus status() {
        return JobStatus.CANCELLED;
    }

    @Override
    public void cancel(Job job, Instant now) {
        throw new IllegalJobStateException(status(), CANCEL_MESSAGE);
    }

    @Override
    public boolean isTerminal() {
        return true;
    }
}
