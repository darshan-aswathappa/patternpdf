package edu.neu.patternpdf.domain.pipeline;

import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import org.springframework.stereotype.Component;

/**
 * Hands out fresh {@link PipelineBuilder}s already wired to the operation factory and storage. Builders hold
 * per-request state, so they are never Spring singletons themselves.
 */
@Component
public class PipelineFactory {

    private final OperationFactory factory;
    private final FileStorage storage;

    public PipelineFactory(OperationFactory factory, FileStorage storage) {
        this.factory = factory;
        this.storage = storage;
    }

    public PipelineBuilder builder() {
        return new PipelineBuilder(factory, storage);
    }
}
