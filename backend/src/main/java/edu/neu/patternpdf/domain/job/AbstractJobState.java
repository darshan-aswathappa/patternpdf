package edu.neu.patternpdf.domain.job;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Pattern: State - Role: default State behavior
 * Why: By default every transition is illegal; concrete states override only
 * the transitions they allow,
 * which keeps each state class focused on what it permits.
 */
abstract class AbstractJobState implements JobState {

    @Override
    public void start(Job job, Instant now) {
        throw illegal("start");
    }

    @Override
    public void reportProgress(Job job, int percent) {
        throw illegal("report progress on");
    }

    @Override
    public void reportStep(Job job, int step, int total, String type) {
        throw illegal("report a step on");
    }

    @Override
    public void complete(Job job, List<UUID> outputFileIds, boolean cached, Instant now) {
        throw illegal("complete");
    }

    @Override
    public void fail(Job job, String message, Instant now) {
        throw illegal("fail");
    }

    @Override
    public void cancel(Job job, Instant now) {
        throw illegal("cancel");
    }

    @Override
    public boolean canRerun() {
        return false;
    }

    @Override
    public void checkRerun() {
        if (!canRerun()) {
            throw illegal("re-run");
        }
    }

    @Override
    public boolean isTerminal() {
        return false;
    }

    protected IllegalJobStateException illegal(String action) {
        return new IllegalJobStateException(status(), "Cannot " + action + " a job that is "
                + status().name().toLowerCase());
    }
}
