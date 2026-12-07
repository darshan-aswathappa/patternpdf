package edu.neu.patternpdf.domain.pipeline;

/** Raised by {@link PipelineBuilder} when the steps cannot be chained; {@code step} is 1-based, or 0 for the whole. */
public class InvalidPipelineException extends RuntimeException {

    private final int step;

    public InvalidPipelineException(int step, String message) {
        super(message);
        this.step = step;
    }

    public int step() {
        return step;
    }
}
