package edu.neu.patternpdf.domain.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.neu.patternpdf.domain.file.FileMetadata;
import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationCancelledException;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.OutputArtifact;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.ProgressReporter;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import edu.neu.patternpdf.support.InMemoryFileStorage;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The composite on its own, with fake leaf operations that append their name to the file content. */
class PipelineOperationTest {

    private final InMemoryFileStorage storage = new InMemoryFileStorage();
    private final List<String> events = new ArrayList<>();
    private final List<Integer> percents = new ArrayList<>();

    private final ProgressReporter recorder = new ProgressReporter() {
        @Override
        public void report(int percent) {
            percents.add(percent);
        }

        @Override
        public void stepStarted(int step, int total, String type) {
            events.add("start " + step + "/" + total + " " + type);
        }

        @Override
        public void stepCompleted(int step, int total, String type) {
            events.add("done " + step + "/" + total + " " + type);
        }
    };

    /** Leaf: reads its single input, appends its name, stores the result. */
    private PdfOperation leaf(String name) {
        return new PdfOperation() {
            @Override
            public String type() {
                return name;
            }

            @Override
            public OperationResult apply(OperationContext ctx) {
                ctx.progress().report(50);
                String content = new String(storage.read(ctx.inputs().get(0).storageKey()), StandardCharsets.UTF_8);
                byte[] next = (content + ">" + name).getBytes(StandardCharsets.UTF_8);
                String key = storage.put(next);
                ctx.progress().report(100);
                return OperationResult.of(new OutputArtifact(key,
                        new FileMetadata(ctx.inputs().get(0).originalName() + "-" + name, "application/pdf",
                                next.length, 1, "x".repeat(64))));
            }
        };
    }

    private PdfOperation failing() {
        return new PdfOperation() {
            @Override
            public String type() {
                return "boom";
            }

            @Override
            public OperationResult apply(OperationContext ctx) {
                throw new OperationException("step exploded");
            }
        };
    }

    private PipelineOperation pipeline(PdfOperation... ops) {
        List<PipelineOperation.Child> children = new ArrayList<>();
        for (PdfOperation op : ops) {
            children.add(new PipelineOperation.Child(op, new MergeOptions()));
        }
        return new PipelineOperation(children, storage);
    }

    private OperationContext start() {
        String key = storage.put("in".getBytes(StandardCharsets.UTF_8));
        return new OperationContext(List.of(new InputFile(UUID.randomUUID(), key, "doc", "application/pdf")),
                new MergeOptions(), "client", recorder);
    }

    private String contentOf(OperationResult result) {
        return new String(storage.read(result.outputs().get(0).storageKey()), StandardCharsets.UTF_8);
    }

    @Test
    void feedsEachOutputIntoTheNextStep() {
        OperationResult result = pipeline(leaf("a"), leaf("b"), leaf("c")).apply(start());
        assertThat(contentOf(result)).isEqualTo("in>a>b>c");
        assertThat(result.outputs().get(0).metadata().originalName()).isEqualTo("doc-a-b-c");
    }

    @Test
    void reportsStepsAndScalesProgressAcrossTheWholePipeline() {
        pipeline(leaf("a"), leaf("b")).apply(start());
        assertThat(events).containsExactly("start 1/2 a", "done 1/2 a", "start 2/2 b", "done 2/2 b");
        assertThat(percents).containsExactly(25, 50, 75, 100);
    }

    @Test
    void deletesIntermediateFilesButKeepsTheFinalOutput() {
        OperationContext ctx = start();
        int before = storage.size();
        OperationResult result = pipeline(leaf("a"), leaf("b"), leaf("c")).apply(ctx);
        assertThat(storage.size()).as("only the final output was added").isEqualTo(before + 1);
        assertThat(storage.exists(result.outputs().get(0).storageKey())).isTrue();
        assertThat(storage.exists(ctx.inputs().get(0).storageKey())).as("inputs are untouched").isTrue();
    }

    @Test
    void cleansUpWhenAStepFails() {
        OperationContext ctx = start();
        int before = storage.size();
        assertThatThrownBy(() -> pipeline(leaf("a"), leaf("b"), failing()).apply(ctx))
                .isInstanceOf(OperationException.class).hasMessage("step exploded");
        assertThat(storage.size()).isEqualTo(before);
        assertThat(events).containsExactly("start 1/3 a", "done 1/3 a", "start 2/3 b", "done 2/3 b", "start 3/3 boom");
    }

    @Test
    void aPipelineCanBeAStepOfAnotherPipeline() {
        PipelineOperation inner = pipeline(leaf("b"), leaf("c"));
        OperationResult result = pipeline(leaf("a"), inner, leaf("d")).apply(start());
        assertThat(contentOf(result)).isEqualTo("in>a>b>c>d");
        assertThat(events).contains("start 2/3 pipeline", "done 2/3 pipeline");
    }

    @Test
    void stopsBeforeTheNextStepWhenCancelled() {
        OperationContext ctx = start();
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> pipeline(leaf("a")).apply(ctx))
                    .isInstanceOf(OperationCancelledException.class);
        } finally {
            Thread.interrupted();
        }
        assertThat(events).isEmpty();
    }

    @Test
    void needsAtLeastOneStep() {
        assertThatThrownBy(() -> new PipelineOperation(List.of(), storage))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
