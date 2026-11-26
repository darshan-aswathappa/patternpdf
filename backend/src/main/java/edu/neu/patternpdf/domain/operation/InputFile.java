package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.file.StoredFile;
import java.util.UUID;

/** Lightweight, persistence-free reference to an input file. */
public record InputFile(UUID id, String storageKey, String originalName, String contentType) {

    public static InputFile from(StoredFile file) {
        return new InputFile(file.getId(), file.getStorageKey(), file.getOriginalName(), file.getContentType());
    }
}
