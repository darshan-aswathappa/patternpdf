package edu.neu.patternpdf.domain.command;

import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.JobEventPublisher;
import edu.neu.patternpdf.domain.operation.OperationCancelledException;
import edu.neu.patternpdf.domain.operation.ProgressReporter;
import java.util.UUID;

/**
 * Turns an operation's progress callbacks into {@link JobEvent}s. It remembers the running pipeline step, so
 * every progress event says "step 2 of 4: watermark". Reporting is also a cancellation checkpoint.
 * One instance per job run, used only by the job's worker thread.
 */
final class EventProgressReporter implements ProgressReporter {

    private final UUID jobId;
    private final JobEventPublisher publisher;
    private int lastPercent;
    private Integer step;
    private Integer totalSteps;
    private String stepType;

    EventProgressReporter(UUID jobId, JobEventPublisher publisher) {
        this.jobId = jobId;
        this.publisher = publisher;
    }

    @Override
    public void report(int percent) {
        checkCancelled();
        lastPercent = Math.max(lastPercent, percent);
        publishProgress();
    }

    @Override
    public void stepStarted(int stepNumber, int total, String type) {
        checkCancelled();
        if (step != null && totalSteps != null && total != totalSteps) {
            return; // a pipeline nested inside a step: keep reporting the outer step
        }
        step = stepNumber;
        totalSteps = total;
        stepType = type;
        publishProgress();
    }

    @Override
    public void stepCompleted(int stepNumber, int total, String type) {
        if (totalSteps != null && total == totalSteps && stepNumber == step) {
            publisher.publish(new JobEvent.StepCompleted(jobId, stepNumber, total, type));
        }
    }

    @Override
    public void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new OperationCancelledException();
        }
    }

    private void publishProgress() {
        publisher.publish(new JobEvent.JobProgress(jobId, lastPercent, step, totalSteps, stepType));
    }
}
