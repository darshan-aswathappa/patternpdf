package edu.neu.patternpdf.domain.decorator;

import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pattern: Decorator — Role: ConcreteDecorator
 * Why: Logs the start, end and failure of every operation in one place. It logs counts and types only, never
 * options, so passwords cannot leak into logs.
 */
public class LoggingOperationDecorator extends OperationDecorator {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingOperationDecorator.class);

    public LoggingOperationDecorator(PdfOperation delegate) {
        super(delegate);
    }

    @Override
    public OperationResult apply(OperationContext context) {
        LOG.info("Starting {} on {} input(s)", type(), context.inputs().size());
        try {
            OperationResult result = delegate.apply(context);
            LOG.info("Finished {} with {} output(s){}", type(), result.outputs().size(),
                    result.cached() ? " (from cache)" : "");
            return result;
        } catch (RuntimeException e) {
            LOG.info("{} failed: {}", type(), e.getMessage());
            throw e;
        }
    }
}
