package edu.neu.patternpdf.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Body of {@code POST /api/jobs}. */
public record SubmitJobRequest(
        @NotBlank String type,
        @NotEmpty @Size(max = 100) List<UUID> inputFileIds,
        Map<String, Object> options) {
}
