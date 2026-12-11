package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;

/**
 * Pattern: Factory Method - Role: Creator (one Spring bean per tool, collected
 * into a registry)
 * Why: Each tool knows how to build itself from typed options. A new tool is a
 * new provider bean;
 * {@link OperationFactory}, the controllers and {@code GET /api/tools} need no
 * change.
 *
 * @param <O> the tool's options record
 */
public interface OperationProvider<O extends OperationOptions> {

    default String type() {
        return descriptor().type();
    }

    ToolDescriptor descriptor();

    Class<O> optionsType();

    /** The factory method. */
    PdfOperation create(O options);
}
