package edu.neu.patternpdf.domain.pipeline;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The steps of a pipeline as plain data ({@code type} plus normalized options without secrets). This is what
 * is saved on the job row, and what a re-run reads back.
 */
public record PipelineOptions(List<Step> steps) implements OperationOptions {

    public static final String STEPS = "steps";

    public PipelineOptions {
        steps = List.copyOf(steps);
    }

    /** JSON-friendly form stored in the job's {@code options} column. */
    public Map<String, Object> toMap() {
        List<Map<String, Object>> list = steps.stream().map(Step::toMap).toList();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(STEPS, list);
        return map;
    }

    /** One step: a tool type and its options. */
    public record Step(String type, Map<String, Object> options) {

        public Step {
            options = options == null ? Map.of() : Map.copyOf(options);
        }

        Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("type", type);
            map.put("options", options);
            return map;
        }
    }
}
