package edu.neu.patternpdf.infrastructure.storage;

/**
 * Pattern: Adapter - Role: Target
 * Why: The rest of the app stores and reads bytes through this interface. Phase
 * 1 adapts the local
 * filesystem; Phase 2 adds a MinIO adapter selected purely by configuration.
 */
public interface FileStorage {

    /** Stores the content and returns an opaque storage key. */
    String put(byte[] content);

    /** Reads the full content for a key. */
    byte[] read(String key);

    void delete(String key);

    boolean exists(String key);
}
