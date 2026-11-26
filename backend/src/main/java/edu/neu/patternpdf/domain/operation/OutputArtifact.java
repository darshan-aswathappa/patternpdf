package edu.neu.patternpdf.domain.operation;

import edu.neu.patternpdf.domain.file.FileMetadata;

/** An output already written to storage, not yet registered in the file catalog. */
public record OutputArtifact(String storageKey, FileMetadata metadata) {
}
