package edu.neu.patternpdf.domain.job;

import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Pattern: State - Role: Context
 * Why: Public lifecycle methods delegate to the current {@link JobState}; only
 * states (same package) may
 * change status, timestamps, progress or outputs, so illegal transitions are
 * impossible from outside.
 */
@Entity
@Table(name = "job")
public class Job {

    private static final int MAX_ERROR_LENGTH = 2000;

    @Id
    private UUID id;

    @Column(name = "client_id", nullable = false, updatable = false)
    private String clientId;

    @Column(name = "type", nullable = false, updatable = false)
    private String type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private JobStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "options", nullable = false, updatable = false, columnDefinition = "jsonb")
    private Map<String, Object> options;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "input_file_ids", nullable = false, updatable = false, columnDefinition = "uuid[]")
    private List<UUID> inputFileIds;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "output_file_ids", nullable = false, columnDefinition = "uuid[]")
    private List<UUID> outputFileIds;

    @Column(name = "progress", nullable = false)
    private int progress;

    @Column(name = "current_step")
    private Integer currentStep;

    @Column(name = "total_steps")
    private Integer totalSteps;

    @Column(name = "step_type")
    private String stepType;

    @Column(name = "cached", nullable = false)
    private boolean cached;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "rerun_of", updatable = false)
    private UUID rerunOf;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected Job() {
        // for JPA
    }

    public static Job queue(String clientId, String type, Map<String, Object> options, List<UUID> inputFileIds,
            Instant now) {
        return queue(clientId, type, options, inputFileIds, null, now);
    }

    /** Queues a job; {@code rerunOf} links a re-run to the job it repeats. */
    public static Job queue(String clientId, String type, Map<String, Object> options, List<UUID> inputFileIds,
            UUID rerunOf, Instant now) {
        Trace.step(Pattern.STATE, "The job", "Job.queue",
                "A new job starts out as QUEUED. What it is allowed to do next is decided by its current state.");
        Job job = new Job();
        job.id = UUID.randomUUID();
        job.clientId = clientId;
        job.type = type;
        job.status = JobStatus.QUEUED;
        job.options = Map.copyOf(options);
        job.inputFileIds = List.copyOf(inputFileIds);
        job.outputFileIds = new ArrayList<>();
        job.progress = 0;
        job.rerunOf = rerunOf;
        job.createdAt = now;
        return job;
    }

    // ---- behavior: delegated to the current state ----

    public JobState state() {
        return status.state();
    }

    public void start(Instant now) {
        state().start(this, now);
    }

    public void reportProgress(int percent) {
        state().reportProgress(this, percent);
    }

    /** Records which pipeline step is running (1-based). */
    public void reportStep(int step, int total, String type) {
        state().reportStep(this, step, total, type);
    }

    public void complete(List<UUID> outputs, Instant now) {
        complete(outputs, false, now);
    }

    /**
     * Completes the job; {@code cached} says the outputs came from the result
     * cache.
     */
    public void complete(List<UUID> outputs, boolean fromCache, Instant now) {
        state().complete(this, outputs, fromCache, now);
    }

    public void fail(String message, Instant now) {
        state().fail(this, message, now);
    }

    public void cancel(Instant now) {
        state().cancel(this, now);
    }

    public boolean canRerun() {
        return state().canRerun();
    }

    /**
     * Throws {@link IllegalJobStateException} (HTTP 409) with the current state's
     * reason if re-run is not allowed.
     */
    public void checkRerun() {
        state().checkRerun();
    }

    // ---- mutators reserved for JobState implementations ----

    void transitionTo(JobStatus next) {
        this.status = next;
    }

    void markStarted(Instant now) {
        this.startedAt = now;
    }

    void markFinished(Instant now, String error) {
        this.finishedAt = now;
        this.errorMessage = error == null || error.length() <= MAX_ERROR_LENGTH
                ? error
                : error.substring(0, MAX_ERROR_LENGTH);
    }

    void setProgress(int progress) {
        this.progress = progress;
    }

    void setStep(int step, int total, String type) {
        this.currentStep = step;
        this.totalSteps = total;
        this.stepType = type;
    }

    void markCached(boolean fromCache) {
        this.cached = fromCache;
    }

    void setOutputFileIds(List<UUID> outputs) {
        this.outputFileIds = new ArrayList<>(outputs);
    }

    // ---- read access ----

    public UUID getId() {
        return id;
    }

    public String getClientId() {
        return clientId;
    }

    public String getType() {
        return type;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Map<String, Object> getOptions() {
        return Map.copyOf(options);
    }

    public List<UUID> getInputFileIds() {
        return List.copyOf(inputFileIds);
    }

    public List<UUID> getOutputFileIds() {
        return List.copyOf(outputFileIds);
    }

    public int getProgress() {
        return progress;
    }

    public Integer getCurrentStep() {
        return currentStep;
    }

    public Integer getTotalSteps() {
        return totalSteps;
    }

    public String getStepType() {
        return stepType;
    }

    public boolean isCached() {
        return cached;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public UUID getRerunOf() {
        return rerunOf;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
