package edu.neu.patternpdf.domain.job;

import java.time.Instant;

/**
 * Pattern: State - Role: ConcreteState
 * Why: Terminal success. Cancelling is refused with this state's own message
 * (HTTP 409); re-run is allowed.
 */
final class CompletedState extends AbstractJobState {

    static final String CANCEL_MESSAGE = "Job has already completed, so it can no longer be cancelled";

    @Override
    public JobStatus status() {
        return JobStatus.COMPLETED;
    }

    @Override
    public void cancel(Job job, Instant now) {
        throw new IllegalJobStateException(status(), CANCEL_MESSAGE);
    }

    @Override
    public boolean canRerun() {
        return true;
    }

    @Override
    public boolean isTerminal() {
        return true;
    }
}
