package edu.neu.patternpdf.support;

import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import edu.neu.patternpdf.infrastructure.storage.StorageException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Test double for {@link FileStorage}. */
public class InMemoryFileStorage implements FileStorage {

    private final Map<String, byte[]> files = new ConcurrentHashMap<>();

    @Override
    public String put(byte[] content) {
        String key = UUID.randomUUID().toString();
        files.put(key, content.clone());
        return key;
    }

    @Override
    public byte[] read(String key) {
        byte[] content = files.get(key);
        if (content == null) {
            throw new StorageException("missing " + key);
        }
        return content.clone();
    }

    @Override
    public void delete(String key) {
        files.remove(key);
    }

    @Override
    public boolean exists(String key) {
        return files.containsKey(key);
    }

    /** Snapshot of all keys. */
    public Set<String> keys() {
        return Set.copyOf(files.keySet());
    }

    /** Number of stored files, for leak checks. */
    public int size() {
        return files.size();
    }
}
