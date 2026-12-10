package edu.neu.patternpdf.domain.job;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Pattern: State - Role: State
 * Why: Which actions are legal depends on the job's status (cancel only while
 * queued/processing, re-run only
 * once completed/failed). Each state answers for itself instead of scattered
 * {@code if (status == ...)} checks.
 */
public interface JobState {

    JobStatus status();

    void start(Job job, Instant now);

    void reportProgress(Job job, int percent);

    void reportStep(Job job, int step, int total, String type);

    void complete(Job job, List<UUID> outputFileIds, boolean cached, Instant now);

    void fail(Job job, String message, Instant now);

    void cancel(Job job, Instant now);

    boolean canRerun();

    /**
     * Throws {@link IllegalJobStateException} unless a re-run is allowed in this
     * state.
     */
    void checkRerun();

    boolean isTerminal();
}
