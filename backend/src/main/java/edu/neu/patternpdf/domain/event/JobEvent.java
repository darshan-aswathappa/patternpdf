package edu.neu.patternpdf.domain.event;

import java.util.List;
import java.util.UUID;

/**
 * Pattern: Observer - Role: the notification passed from subject to observers
 * Why: One small immutable record per thing that happens to a job. Observers
 * switch on the type they care
 * about and ignore the rest. {@link #name()} is also the SSE event name the
 * browser listens for.
 */
public sealed interface JobEvent {

    UUID jobId();

    /** Short, stable name, e.g. {@code progress}. */
    String name();

    /** Whether no more events will follow for this job. */
    default boolean terminal() {
        return false;
    }

    /** The worker picked the job up. */
    record JobStarted(UUID jobId, String type) implements JobEvent {
        @Override
        public String name() {
            return "started";
        }
    }

    /**
     * Overall progress 0–100. For pipelines,
     * {@code step}/{@code totalSteps}/{@code stepType} say which step is
     * running; for single tools they are null.
     */
    record JobProgress(UUID jobId, int percent, Integer step, Integer totalSteps, String stepType)
            implements JobEvent {
        @Override
        public String name() {
            return "progress";
        }
    }

    /** One pipeline step finished. */
    record StepCompleted(UUID jobId, int step, int totalSteps, String stepType) implements JobEvent {
        @Override
        public String name() {
            return "step-completed";
        }
    }

    /** The job finished and its outputs are registered. */
    record JobCompleted(UUID jobId, List<UUID> outputFileIds) implements JobEvent {
        public JobCompleted {
            outputFileIds = List.copyOf(outputFileIds);
        }

        @Override
        public String name() {
            return "completed";
        }

        @Override
        public boolean terminal() {
            return true;
        }
    }

    /** The job failed; {@code message} is safe to show to the user. */
    record JobFailed(UUID jobId, String message) implements JobEvent {
        @Override
        public String name() {
            return "failed";
        }

        @Override
        public boolean terminal() {
            return true;
        }
    }

    /**
     * The user cancelled the job. Not in the original plan's list, but without it
     * an open SSE stream would
     * never learn that a cancelled job is over.
     */
    record JobCancelled(UUID jobId) implements JobEvent {
        @Override
        public String name() {
            return "cancelled";
        }

        @Override
        public boolean terminal() {
            return true;
        }
    }

    /**
     * Demo only: one moment of the job's run at which a design pattern did its work
     * (see
     * {@code domain.trace}). Sent only for jobs submitted with the demo header.
     */
    record PatternTraced(UUID jobId, int seq, String pattern, String role, String site, String detail,
            String thread, long atMillis) implements JobEvent {
        @Override
        public String name() {
            return "trace";
        }
    }
}
