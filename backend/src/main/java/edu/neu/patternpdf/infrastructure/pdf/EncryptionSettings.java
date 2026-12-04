package edu.neu.patternpdf.infrastructure.pdf;

/**
 * How to protect a document. The user password opens it; the owner password unlocks full permissions.
 * {@code toString} never prints the passwords.
 */
public record EncryptionSettings(String userPassword, String ownerPassword, boolean allowPrinting,
                                 boolean allowCopying) {

    public EncryptionSettings {
        if (userPassword == null || userPassword.isEmpty() || ownerPassword == null || ownerPassword.isEmpty()) {
            throw new IllegalArgumentException("Both passwords are required");
        }
    }

    @Override
    public String toString() {
        return "EncryptionSettings[allowPrinting=" + allowPrinting + ", allowCopying=" + allowCopying + "]";
    }
}
