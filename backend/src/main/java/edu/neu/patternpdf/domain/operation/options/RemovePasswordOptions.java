package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import jakarta.validation.constraints.Size;

/** The password that opens the PDF; blank for files that only restrict permissions. Hidden in {@code toString}. */
public record RemovePasswordOptions(@Size(max = EncryptOptions.MAX_PASSWORD) String password)
        implements OperationOptions {

    @Override
    public String toString() {
        return "RemovePasswordOptions[password=***]";
    }
}
