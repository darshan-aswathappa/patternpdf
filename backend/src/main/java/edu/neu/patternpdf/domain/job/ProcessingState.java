package edu.neu.patternpdf.domain.job;

import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Pattern: State - Role: ConcreteState
 * Why: Only a running job accepts progress (and pipeline steps) and can
 * complete; it can also fail or be
 * cancelled mid-run.
 */
final class ProcessingState extends AbstractJobState {

    private static final int MAX_RUNNING_PROGRESS = 99;

    @Override
    public JobStatus status() {
        return JobStatus.PROCESSING;
    }

    @Override
    public void reportProgress(Job job, int percent) {
        int clamped = Math.max(0, Math.min(MAX_RUNNING_PROGRESS, percent));
        if (clamped > job.getProgress()) {
            job.setProgress(clamped);
        }
    }

    @Override
    public void reportStep(Job job, int step, int total, String type) {
        if (step < 1 || total < step) {
            throw new IllegalArgumentException("Invalid step " + step + " of " + total);
        }
        job.setStep(step, total, type);
    }

    @Override
    public void complete(Job job, List<UUID> outputFileIds, boolean cached, Instant now) {
        Trace.step(Pattern.STATE, "The 'processing' state", "ProcessingState.complete",
                "Moving from processing to completed, with " + outputFileIds.size()
                        + " output file(s). Only a running job can complete.");
        job.transitionTo(JobStatus.COMPLETED);
        job.setOutputFileIds(outputFileIds);
        job.markCached(cached);
        job.setProgress(100);
        job.markFinished(now, null);
    }

    @Override
    public void fail(Job job, String message, Instant now) {
        Trace.step(Pattern.STATE, "The 'processing' state", "ProcessingState.fail",
                "Moving from processing to failed. The error message is saved on the job.");
        job.transitionTo(JobStatus.FAILED);
        job.markFinished(now, message);
    }

    @Override
    public void cancel(Job job, Instant now) {
        job.transitionTo(JobStatus.CANCELLED);
        job.markFinished(now, null);
    }
}
