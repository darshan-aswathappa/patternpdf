package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.file.StoredFile;
import java.util.UUID;

/**
 * Lightweight, persistence-free reference to an input file. {@code id} is null for intermediate pipeline files;
 * {@code sha256} is null when the hash is not known yet.
 */
public record InputFile(UUID id, String storageKey, String originalName, String contentType, String sha256) {

    public InputFile(UUID id, String storageKey, String originalName, String contentType) {
        this(id, storageKey, originalName, contentType, null);
    }

    public static InputFile from(StoredFile file) {
        return new InputFile(file.getId(), file.getStorageKey(), file.getOriginalName(), file.getContentType(),
                file.getSha256());
    }
}
