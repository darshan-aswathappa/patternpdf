package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Passwords and permissions for Encrypt PDF. A blank owner password means "generate a random one".
 * {@code toString} hides both passwords so they can never end up in a log line.
 */
public record EncryptOptions(
        @NotBlank @Size(max = EncryptOptions.MAX_PASSWORD) String userPassword,
        @Size(max = EncryptOptions.MAX_PASSWORD) String ownerPassword,
        @NotNull Boolean allowPrinting,
        @NotNull Boolean allowCopying) implements OperationOptions {

    public static final int MAX_PASSWORD = 128;

    public boolean hasOwnerPassword() {
        return ownerPassword != null && !ownerPassword.isBlank();
    }

    @Override
    public String toString() {
        return "EncryptOptions[allowPrinting=" + allowPrinting + ", allowCopying=" + allowCopying + "]";
    }
}
