package edu.neu.patternpdf.domain.job;

import java.time.Instant;

/**
 * Pattern: State — Role: ConcreteState
 * Why: A queued job may start, be cancelled before it runs, or fail (e.g. the executor rejected it).
 */
final class QueuedState extends AbstractJobState {

    @Override
    public JobStatus status() {
        return JobStatus.QUEUED;
    }

    @Override
    public void start(Job job, Instant now) {
        job.transitionTo(JobStatus.PROCESSING);
        job.markStarted(now);
    }

    @Override
    public void fail(Job job, String message, Instant now) {
        job.transitionTo(JobStatus.FAILED);
        job.markFinished(now, message);
    }

    @Override
    public void cancel(Job job, Instant now) {
        job.transitionTo(JobStatus.CANCELLED);
        job.markFinished(now, null);
    }
}
