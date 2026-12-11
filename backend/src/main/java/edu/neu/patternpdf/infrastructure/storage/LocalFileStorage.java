package edu.neu.patternpdf.infrastructure.storage;

import edu.neu.patternpdf.infrastructure.config.PatternPdfProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Pattern: Adapter - Role: Adapter (adaptee: java.nio.file)
 * Why: Maps opaque storage keys onto files under a root directory. Keys are
 * generated here and
 * re-validated on every access, so a caller can never escape the root (no path
 * traversal).
 */
@Component
@ConditionalOnProperty(name = "patternpdf.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorage implements FileStorage {

    private static final Pattern KEY_FORMAT = Pattern.compile("^[0-9a-f]{2}/[0-9a-f\\-]{36}$");

    private final Path root;

    public LocalFileStorage(PatternPdfProperties properties) {
        this.root = Path.of(properties.storage().localRoot()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new StorageException("Cannot create storage root " + root, e);
        }
    }

    @Override
    public String put(byte[] content) {
        String id = UUID.randomUUID().toString();
        String key = id.substring(0, 2) + "/" + id;
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return key;
        } catch (IOException e) {
            throw new StorageException("Failed to store file", e);
        }
    }

    @Override
    public byte[] read(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (NoSuchFileException e) {
            throw new StorageException("Stored file not found: " + key, e);
        } catch (IOException e) {
            throw new StorageException("Failed to read stored file " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new StorageException("Failed to delete stored file " + key, e);
        }
    }

    @Override
    public boolean exists(String key) {
        return Files.isRegularFile(resolve(key));
    }

    private Path resolve(String key) {
        if (key == null || !KEY_FORMAT.matcher(key).matches()) {
            throw new StorageException("Invalid storage key");
        }
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new StorageException("Invalid storage key");
        }
        return path;
    }
}
