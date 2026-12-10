package edu.neu.patternpdf.domain.job;

import java.time.Instant;

/**
 * Pattern: State - Role: ConcreteState
 * Why: Terminal failure. Nothing to cancel; re-run is allowed so the user can
 * retry.
 */
final class FailedState extends AbstractJobState {

    static final String CANCEL_MESSAGE = "Job has already failed, so there is nothing to cancel";

    @Override
    public JobStatus status() {
        return JobStatus.FAILED;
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
