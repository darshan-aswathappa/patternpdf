package edu.neu.patternpdf.domain.job;

/** An action is not allowed in the job's current state (mapped to HTTP 409). */
public class IllegalJobStateException extends RuntimeException {

    private final JobStatus status;

    public IllegalJobStateException(JobStatus status, String message) {
        super(message);
        this.status = status;
    }

    public JobStatus status() {
        return status;
    }
}
