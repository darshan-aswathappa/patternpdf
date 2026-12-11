package edu.neu.patternpdf.domain.operation;

/**
 * Pattern: Template Method / Command receiver - Role: common component
 * interface
 * Why: The single abstraction every tool implements. The executor, factory
 * (and, from Phase 2, pipelines,
 * decorators and proxies) all speak this interface, so they never need to know
 * which tool they run.
 */
public interface PdfOperation {

    /** Stable identifier such as {@code "merge"} or {@code "compress"}. */
    String type();

    /**
     * Reads the inputs described by the context and returns references to the
     * stored outputs.
     */
    OperationResult apply(OperationContext context);
}
