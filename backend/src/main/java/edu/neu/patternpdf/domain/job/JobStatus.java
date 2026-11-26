package edu.neu.patternpdf.domain.job;

/** Persisted job status; each value maps to the {@link JobState} object that defines its behavior. */
public enum JobStatus {
    QUEUED,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED;

    private static final JobState QUEUED_STATE = new QueuedState();
    private static final JobState PROCESSING_STATE = new ProcessingState();
    private static final JobState COMPLETED_STATE = new CompletedState();
    private static final JobState FAILED_STATE = new FailedState();
    private static final JobState CANCELLED_STATE = new CancelledState();

    /** The (stateless, shared) state object for this status. */
    public JobState state() {
        return switch (this) {
            case QUEUED -> QUEUED_STATE;
            case PROCESSING -> PROCESSING_STATE;
            case COMPLETED -> COMPLETED_STATE;
            case FAILED -> FAILED_STATE;
            case CANCELLED -> CANCELLED_STATE;
        };
    }
}
