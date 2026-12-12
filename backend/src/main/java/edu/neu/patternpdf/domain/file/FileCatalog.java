package edu.neu.patternpdf.domain.file;

import edu.neu.patternpdf.infrastructure.config.PatternPdfProperties;
import edu.neu.patternpdf.infrastructure.persistence.StoredFileRepository;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps file bytes (in {@link FileStorage}) and file metadata (in the database) consistent, and
 * enforces that a client can only see its own files.
 */
@Service
public class FileCatalog {

    private static final Logger LOG = LoggerFactory.getLogger(FileCatalog.class);
    /** Matches the batch size of {@code findTop500ByExpiresAtBefore}. */
    public static final int PURGE_BATCH = 500;

    private final FileStorage storage;
    private final StoredFileRepository repository;
    private final Duration ttl;
    private final Clock clock;

    public FileCatalog(FileStorage storage, StoredFileRepository repository, PatternPdfProperties properties,
                       Clock clock) {
        this.storage = storage;
        this.repository = repository;
        this.ttl = properties.files().ttl();
        this.clock = clock;
    }

    /** Stores new content and registers it for the client. */
    @Transactional
    public StoredFile register(String clientId, String originalName, String contentType, byte[] content,
                               Integer pageCount) {
        String key = storage.put(content);
        FileMetadata metadata = new FileMetadata(originalName, contentType, content.length, pageCount,
                Hashing.sha256Hex(content));
        return registerStored(clientId, key, metadata);
    }

    /** Registers content that an operation already wrote to storage. */
    @Transactional
    public StoredFile registerStored(String clientId, String storageKey, FileMetadata metadata) {
        Instant now = clock.instant();
        return repository.save(StoredFile.create(metadata, clientId, storageKey, now, now.plus(ttl)));
    }

    @Transactional(readOnly = true)
    public StoredFile get(String clientId, UUID id) {
        return repository.findByIdAndClientId(id, clientId).orElseThrow(() -> new FileNotFoundException(id));
    }

    /** Returns the requested files in the same order as {@code ids}; fails if any is missing. */
    @Transactional(readOnly = true)
    public List<StoredFile> getAll(String clientId, List<UUID> ids) {
        Map<UUID, StoredFile> found = repository.findAllByIdInAndClientId(ids, clientId).stream()
                .collect(Collectors.toMap(StoredFile::getId, Function.identity()));
        return ids.stream().map(id -> {
            StoredFile file = found.get(id);
            if (file == null) {
                throw new FileNotFoundException(id);
            }
            return file;
        }).toList();
    }

    /** The files among {@code ids} that still exist for the client; missing ones are skipped. */
    @Transactional(readOnly = true)
    public Map<UUID, StoredFile> findExisting(String clientId, List<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return repository.findAllByIdInAndClientId(ids, clientId).stream()
                .collect(Collectors.toMap(StoredFile::getId, Function.identity()));
    }

    /**
     * Deletes one batch of expired files: bytes first, then the row. A file whose bytes cannot be deleted keeps its
     * row, so the next run tries again. Returns how many files were removed.
     */
    @Transactional
    public int purgeExpired() {
        int removed = 0;
        for (StoredFile file : repository.findTop500ByExpiresAtBefore(clock.instant())) {
            try {
                storage.delete(file.getStorageKey());
                repository.delete(file);
                removed++;
            } catch (RuntimeException e) {
                LOG.warn("Could not purge expired file {}", file.getId(), e);
            }
        }
        return removed;
    }

    public byte[] read(StoredFile file) {
        return storage.read(file.getStorageKey());
    }
}
