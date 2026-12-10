package edu.neu.patternpdf.domain.command;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;

/**
 * A validated, ready-to-queue command: the operation (tool or pipeline), its typed options, the descriptor that
 * decides which input files are valid, and the spec to store (secrets removed).
 */
public record PreparedCommand(CommandSpec spec, PdfOperation operation, OperationOptions options,
                              ToolDescriptor inputTool) {
}
