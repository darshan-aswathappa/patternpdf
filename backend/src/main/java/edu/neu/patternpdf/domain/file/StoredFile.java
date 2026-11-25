package edu.neu.patternpdf.domain.file;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Metadata row for an uploaded or produced file. Instances are effectively immutable after creation. */
@Entity
@Table(name = "stored_file")
public class StoredFile {

    public static final String PDF = "application/pdf";

    @Id
    private UUID id;

    @Column(name = "client_id", nullable = false, updatable = false)
    private String clientId;

    @Column(name = "original_name", nullable = false, updatable = false)
    private String originalName;

    @Column(name = "storage_key", nullable = false, updatable = false)
    private String storageKey;

    @Column(name = "content_type", nullable = false, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Column(name = "page_count", updatable = false)
    private Integer pageCount;

    @Column(name = "sha256", nullable = false, updatable = false, columnDefinition = "bpchar(64)")
    private String sha256;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    protected StoredFile() {
        // for JPA
    }

    private StoredFile(FileMetadata metadata, String clientId, String storageKey, Instant now, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.clientId = clientId;
        this.originalName = metadata.originalName();
        this.storageKey = storageKey;
        this.contentType = metadata.contentType();
        this.sizeBytes = metadata.sizeBytes();
        this.pageCount = metadata.pageCount();
        this.sha256 = metadata.sha256();
        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    public static StoredFile create(FileMetadata metadata, String clientId, String storageKey, Instant now,
                                    Instant expiresAt) {
        return new StoredFile(metadata, clientId, storageKey, now, expiresAt);
    }

    public UUID getId() {
        return id;
    }

    public String getClientId() {
        return clientId;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public Integer getPageCount() {
        return pageCount;
    }

    public String getSha256() {
        return sha256;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isPdf() {
        return PDF.equals(contentType);
    }
}
