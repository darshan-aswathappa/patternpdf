package edu.neu.patternpdf.infrastructure.persistence;

import edu.neu.patternpdf.domain.file.StoredFile;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link StoredFile}; all lookups are scoped by client id. */
public interface StoredFileRepository extends JpaRepository<StoredFile, UUID> {

    Optional<StoredFile> findByIdAndClientId(UUID id, String clientId);

    List<StoredFile> findAllByIdInAndClientId(Collection<UUID> ids, String clientId);

    /** One batch of files whose expiry time has passed; callers loop until a batch comes back short. */
    List<StoredFile> findTop500ByExpiresAtBefore(Instant cutoff);
}
