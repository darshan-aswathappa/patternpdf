package edu.neu.patternpdf.domain.file;

import java.util.UUID;

/** A file id does not exist for the requesting client. */
public class FileNotFoundException extends RuntimeException {

    public FileNotFoundException(UUID id) {
        super("File " + id + " was not found");
    }
}
