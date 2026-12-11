package edu.neu.patternpdf.domain.pipeline;

import edu.neu.patternpdf.domain.operation.factory.ConfiguredOperation;
import edu.neu.patternpdf.domain.operation.factory.InvalidOptionsException;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor.OutputKind;
import edu.neu.patternpdf.domain.operation.factory.UnknownOperationException;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pattern: Builder - Role: Builder (product: {@link Pipeline})
 * Why: A pipeline has a variable number of steps, each with its own options,
 * and the steps must fit together.
 * The builder reads like the pipeline
 * ({@code from(ids).then("merge", o).then("compress", o).build()}),
 * checks every step against the one before it, and only then produces an
 * immutable {@link PipelineOperation}.
 * Each step is created through the unchanged {@link OperationFactory}.
 */
public final class PipelineBuilder {

    public static final int MAX_STEPS = 10;

    private final OperationFactory factory;
    private final FileStorage storage;
    private final List<UUID> inputFileIds = new ArrayList<>();
    private final List<PipelineOptions.Step> steps = new ArrayList<>();

    PipelineBuilder(OperationFactory factory, FileStorage storage) {
        this.factory = factory;
        this.storage = storage;
    }

    /** The uploaded files the first step reads, in order. */
    public PipelineBuilder from(List<UUID> fileIds) {
        inputFileIds.clear();
        inputFileIds.addAll(fileIds);
        return this;
    }

    /** Appends a step. Options are validated in {@link #build()}. */
    public PipelineBuilder then(String type, Map<String, Object> options) {
        steps.add(new PipelineOptions.Step(type, options));
        Trace.step(Pattern.BUILDER, "Step-by-step builder", "PipelineBuilder.then",
                "Step " + steps.size() + " ('" + type + "') is added to the list. Nothing is built or checked yet.");
        return this;
    }

    public Pipeline build() {
        if (inputFileIds.isEmpty()) {
            throw new InvalidPipelineException(0, "A pipeline needs at least one input file");
        }
        if (steps.isEmpty()) {
            throw new InvalidPipelineException(0, "Add at least one step to the pipeline");
        }
        if (steps.size() > MAX_STEPS) {
            throw new InvalidPipelineException(0, "A pipeline can have at most " + MAX_STEPS + " steps");
        }
        List<PipelineOperation.Child> children = new ArrayList<>();
        List<PipelineOptions.Step> persisted = new ArrayList<>();
        ToolDescriptor previous = null;
        for (int i = 0; i < steps.size(); i++) {
            int number = i + 1;
            ConfiguredOperation configured = configure(number, steps.get(i));
            ToolDescriptor tool = configured.descriptor();
            if (previous == null) {
                checkFirstStep(tool);
            } else {
                checkFollows(number, previous, tool);
            }
            children.add(new PipelineOperation.Child(configured.operation(), configured.options()));
            persisted.add(new PipelineOptions.Step(tool.type(), configured.persistableOptions()));
            previous = tool;
        }
        ToolDescriptor first = factory.descriptor(steps.get(0).type());
        Trace.step(Pattern.BUILDER, "Step-by-step builder", "PipelineBuilder.build",
                "Now that the list is complete, all " + steps.size() + " step(s) are checked to fit together and "
                        + "turned into one finished pipeline.");
        return new Pipeline(new PipelineOperation(children, storage), inputFileIds, new PipelineOptions(persisted),
                first);
    }

    private ConfiguredOperation configure(int number, PipelineOptions.Step step) {
        try {
            return factory.create(step.type(), step.options());
        } catch (UnknownOperationException e) {
            throw new InvalidPipelineException(number, "Step " + number + ": unknown tool '" + step.type() + "'");
        } catch (InvalidOptionsException e) {
            throw new InvalidPipelineException(number, "Step " + number + " (" + factory.descriptor(step.type()).name()
                    + "): " + String.join("; ", e.violations()));
        }
    }

    private void checkFirstStep(ToolDescriptor tool) {
        int count = inputFileIds.size();
        if (count < tool.minInputs() || count > tool.maxInputs()) {
            String expected = tool.minInputs() == tool.maxInputs()
                    ? "exactly " + tool.minInputs()
                    : "between " + tool.minInputs() + " and " + tool.maxInputs();
            throw new InvalidPipelineException(1, "Step 1 (" + tool.name() + ") needs " + expected
                    + " file(s), but the pipeline starts with " + count);
        }
    }

    private static void checkFollows(int number, ToolDescriptor previous, ToolDescriptor tool) {
        String prefix = "Step " + number + " (" + tool.name() + ") cannot follow " + previous.name() + ": ";
        if (tool.minInputs() > 1) {
            throw new InvalidPipelineException(number, prefix + tool.name() + " needs several files, so it can "
                    + "only be the first step");
        }
        OutputKind produced = previous.outputKind();
        if (!tool.inputKind().accepts(produced)) {
            String rule = switch (produced) {
                case TEXT, ZIP -> ", so " + previous.name() + " must be the last step";
                case PROTECTED_PDF -> ", so only Remove Password can come after it";
                default -> "";
            };
            throw new InvalidPipelineException(number, prefix + previous.name() + " produces " + produced.label()
                    + rule);
        }
    }
}
