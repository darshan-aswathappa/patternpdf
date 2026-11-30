package edu.neu.patternpdf.api.dto;

import edu.neu.patternpdf.domain.file.StoredFile;
import java.util.UUID;

/** Public view of a stored file. */
public record FileDto(UUID id, String originalName, String contentType, long sizeBytes, Integer pageCount) {

    public static FileDto from(StoredFile file) {
        return new FileDto(file.getId(), file.getOriginalName(), file.getContentType(), file.getSizeBytes(),
                file.getPageCount());
    }
}
