package edu.neu.patternpdf.domain.file;

/** Descriptive attributes of a file's content, independent of where it is stored. */
public record FileMetadata(String originalName, String contentType, long sizeBytes, Integer pageCount, String sha256) {
}
