package edu.neu.patternpdf.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Body of {@code POST /api/pipelines}: the files to start from and the steps to run, in order. */
public record SubmitPipelineRequest(
        @NotEmpty @Size(max = 100) List<UUID> inputFileIds,
        @NotEmpty @Size(max = 10) List<@Valid Step> steps) {

    /** One step: a tool type from {@code GET /api/tools} and its options. */
    public record Step(@NotBlank String type, Map<String, Object> options) { }
}
