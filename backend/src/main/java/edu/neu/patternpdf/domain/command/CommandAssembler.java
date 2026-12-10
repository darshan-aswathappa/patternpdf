package edu.neu.patternpdf.domain.command;

import edu.neu.patternpdf.domain.operation.factory.ConfiguredOperation;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.factory.OptionDescriptor;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;
import edu.neu.patternpdf.domain.operation.factory.UnknownOperationException;
import edu.neu.patternpdf.domain.pipeline.Pipeline;
import edu.neu.patternpdf.domain.pipeline.PipelineBuilder;
import edu.neu.patternpdf.domain.pipeline.PipelineFactory;
import edu.neu.patternpdf.domain.pipeline.PipelineOptions;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Turns a {@link CommandSpec} back into something runnable, the same way for a new submission and for a
 * re-run: single tools go through the {@link OperationFactory}, pipelines through the {@link PipelineBuilder}.
 * Secrets typed again by the user are merged in here and never written back to the spec.
 */
@Component
public class CommandAssembler {

    private static final String STEPS_PREFIX = "steps.";

    private final OperationFactory factory;
    private final PipelineFactory pipelines;

    public CommandAssembler(OperationFactory factory, PipelineFactory pipelines) {
        this.factory = factory;
        this.pipelines = pipelines;
    }

    public PreparedCommand prepare(CommandSpec spec, Map<String, String> secrets) {
        if (spec.isPipeline()) {
            return preparePipeline(spec, secrets);
        }
        ConfiguredOperation configured = factory.create(spec.type(), withSecrets(spec.options(), secrets, ""));
        CommandSpec stored = CommandSpec.single(spec.type(), spec.inputFileIds(), configured.persistableOptions());
        return new PreparedCommand(stored, configured.operation(), configured.options(), configured.descriptor());
    }

    /** The passwords a re-run of this spec needs, in step order. */
    public List<SecretField> secretFields(CommandSpec spec) {
        List<SecretField> fields = new ArrayList<>();
        if (!spec.isPipeline()) {
            descriptor(spec.type()).ifPresent(tool -> tool.options().stream().filter(OptionDescriptor::isSecret)
                    .forEach(o -> fields.add(new SecretField(o.name(), o.label(), o.required()))));
            return fields;
        }
        List<PipelineOptions.Step> steps = spec.steps();
        for (int i = 0; i < steps.size(); i++) {
            int index = i;
            descriptor(steps.get(i).type()).ifPresent(tool -> tool.options().stream()
                    .filter(OptionDescriptor::isSecret)
                    .forEach(o -> fields.add(new SecretField(STEPS_PREFIX + index + "." + o.name(),
                            "Step " + (index + 1) + " (" + tool.name() + "): " + o.label(), o.required()))));
        }
        return fields;
    }

    private PreparedCommand preparePipeline(CommandSpec spec, Map<String, String> secrets) {
        PipelineBuilder builder = pipelines.builder().from(spec.inputFileIds());
        List<PipelineOptions.Step> steps = spec.steps();
        for (int i = 0; i < steps.size(); i++) {
            PipelineOptions.Step step = steps.get(i);
            builder.then(step.type(), withSecrets(step.options(), secrets, STEPS_PREFIX + i + "."));
        }
        Pipeline pipeline = builder.build();
        CommandSpec stored = CommandSpec.pipeline(pipeline.inputFileIds(), pipeline.options().steps());
        return new PreparedCommand(stored, pipeline.operation(), pipeline.options(), pipeline.firstStep());
    }

    /** Adds the secrets whose path starts with {@code prefix} to a copy of the options. */
    private static Map<String, Object> withSecrets(Map<String, Object> options, Map<String, String> secrets,
                                                   String prefix) {
        Map<String, Object> merged = new LinkedHashMap<>(options);
        secrets.forEach((path, value) -> {
            if (path.startsWith(prefix) && path.indexOf('.', prefix.length()) < 0) {
                merged.put(path.substring(prefix.length()), value);
            }
        });
        return merged;
    }

    private Optional<ToolDescriptor> descriptor(String type) {
        try {
            return Optional.of(factory.descriptor(type));
        } catch (UnknownOperationException e) {
            return Optional.empty();
        }
    }
}
