package edu.neu.patternpdf.api.dto;

import edu.neu.patternpdf.application.PdfFacade.JobDetails;
import edu.neu.patternpdf.domain.command.SecretField;
import edu.neu.patternpdf.domain.job.Job;
import edu.neu.patternpdf.domain.job.JobStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Public view of a job and its outputs. */
public record JobDto(UUID id, String type, JobStatus status, int progress, Integer currentStep, Integer totalSteps,
                     String stepType, Map<String, Object> options, List<UUID> inputFileIds, List<FileDto> outputFiles,
                     String errorMessage, boolean canRerun, boolean cached, UUID rerunOf,
                     List<SecretField> secretOptions, Instant createdAt, Instant startedAt, Instant finishedAt) {

    public static JobDto from(JobDetails details) {
        Job job = details.job();
        return new JobDto(job.getId(), job.getType(), job.getStatus(), job.getProgress(), job.getCurrentStep(),
                job.getTotalSteps(), job.getStepType(), job.getOptions(),
                job.getInputFileIds(), details.outputs().stream().map(FileDto::from).toList(), job.getErrorMessage(),
                job.canRerun(), job.isCached(), job.getRerunOf(), details.secrets(), job.getCreatedAt(),
                job.getStartedAt(), job.getFinishedAt());
    }
}
