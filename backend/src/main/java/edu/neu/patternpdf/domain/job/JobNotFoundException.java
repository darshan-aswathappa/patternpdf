package edu.neu.patternpdf.domain.job;

import java.util.UUID;

/** The job does not exist for the requesting client. */
public class JobNotFoundException extends RuntimeException {

    public JobNotFoundException(UUID id) {
        super("Job " + id + " was not found");
    }
}
