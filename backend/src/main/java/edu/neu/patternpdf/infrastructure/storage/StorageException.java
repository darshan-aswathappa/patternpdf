package edu.neu.patternpdf.infrastructure.storage;

/** Raised when the storage backend cannot complete a read/write. */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
