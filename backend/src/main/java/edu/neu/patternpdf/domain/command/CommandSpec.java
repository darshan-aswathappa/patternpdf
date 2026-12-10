package edu.neu.patternpdf.domain.command;

import edu.neu.patternpdf.domain.job.Job;
import edu.neu.patternpdf.domain.pipeline.PipelineOperation;
import edu.neu.patternpdf.domain.pipeline.PipelineOptions;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pattern: Command - Role: the command's serialized form
 * Why: Everything needed to rebuild an {@link OperationCommand}: the tool type
 * (or {@code pipeline}), the input
 * files and the options. It is written to the job row when a command is queued
 * ({@code type},
 * {@code input_file_ids}, {@code options}) and read back by {@link #fromJob}
 * for a re-run. Secrets are never
 * part of the stored form.
 */
public record CommandSpec(String type, List<UUID> inputFileIds, Map<String, Object> options) {

    public CommandSpec {
        Objects.requireNonNull(type, "type");
        inputFileIds = List.copyOf(inputFileIds);
        options = options == null ? Map.of() : Map.copyOf(options);
    }

    public static CommandSpec single(String type, List<UUID> inputFileIds, Map<String, Object> options) {
        return new CommandSpec(type, inputFileIds, options);
    }

    public static CommandSpec pipeline(List<UUID> inputFileIds, List<PipelineOptions.Step> steps) {
        return new CommandSpec(PipelineOperation.TYPE, inputFileIds, new PipelineOptions(steps).toMap());
    }

    /** Deserializes the command stored on a job row. */
    public static CommandSpec fromJob(Job job) {
        return new CommandSpec(job.getType(), job.getInputFileIds(), job.getOptions());
    }

    public boolean isPipeline() {
        return PipelineOperation.TYPE.equals(type);
    }

    /** The steps of a pipeline spec, read back from the JSON-shaped options. */
    public List<PipelineOptions.Step> steps() {
        if (!isPipeline()) {
            throw new IllegalStateException(type + " is not a pipeline");
        }
        Object raw = options.get(PipelineOptions.STEPS);
        List<PipelineOptions.Step> steps = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> step) {
                    steps.add(new PipelineOptions.Step(String.valueOf(step.get("type")),
                            stringKeys(step.get("options"))));
                }
            }
        }
        return steps;
    }

    private static Map<String, Object> stringKeys(Object raw) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            map.forEach((key, value) -> result.put(String.valueOf(key), value));
        }
        return result;
    }
}
