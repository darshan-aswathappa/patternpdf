package edu.neu.patternpdf.infrastructure.persistence;

import edu.neu.patternpdf.domain.job.Job;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data repository for {@link Job}. Lifecycle updates use row locks. */
public interface JobRepository extends JpaRepository<Job, UUID> {

    Optional<Job> findByIdAndClientId(UUID id, String clientId);

    List<Job> findByClientIdOrderByCreatedAtDesc(String clientId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from Job j where j.id = :id")
    Optional<Job> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from Job j where j.id = :id and j.clientId = :clientId")
    Optional<Job> findByIdAndClientIdForUpdate(@Param("id") UUID id, @Param("clientId") String clientId);
}
