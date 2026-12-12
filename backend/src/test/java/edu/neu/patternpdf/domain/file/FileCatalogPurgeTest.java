package edu.neu.patternpdf.domain.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.neu.patternpdf.infrastructure.config.PatternPdfProperties;
import edu.neu.patternpdf.infrastructure.persistence.StoredFileRepository;
import edu.neu.patternpdf.infrastructure.storage.FileStorage;
import edu.neu.patternpdf.infrastructure.storage.StorageException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class FileCatalogPurgeTest {

    private static final Instant NOW = Instant.parse("2026-01-02T00:00:00Z");

    private final FileStorage storage = mock(FileStorage.class);
    private final StoredFileRepository repository = mock(StoredFileRepository.class);
    private final FileCatalog catalog = new FileCatalog(storage, repository,
            new PatternPdfProperties(new PatternPdfProperties.Storage("local", "/tmp"),
                    new PatternPdfProperties.Files(Duration.ofHours(24)),
                    new PatternPdfProperties.Upload(1, 1),
                    new PatternPdfProperties.Executor(1, 1, 0)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    private StoredFile file(String key) {
        Instant created = NOW.minus(Duration.ofHours(30));
        return StoredFile.create(new FileMetadata("a.pdf", StoredFile.PDF, 1, 1, "0".repeat(64)), "client", key,
                created, created.plus(Duration.ofHours(24)));
    }

    @Test
    void deletesBytesAndRowsOfExpiredFiles() {
        StoredFile first = file("k1");
        StoredFile second = file("k2");
        when(repository.findTop500ByExpiresAtBefore(NOW)).thenReturn(List.of(first, second));

        assertThat(catalog.purgeExpired()).isEqualTo(2);

        verify(storage).delete("k1");
        verify(storage).delete("k2");
        verify(repository).delete(first);
        verify(repository).delete(second);
    }

    @Test
    void keepsTheRowWhenTheBytesCannotBeDeleted() {
        StoredFile stuck = file("stuck");
        StoredFile fine = file("fine");
        when(repository.findTop500ByExpiresAtBefore(NOW)).thenReturn(List.of(stuck, fine));
        org.mockito.Mockito.doThrow(new StorageException("boom", null)).when(storage).delete("stuck");

        assertThat(catalog.purgeExpired()).isEqualTo(1);

        verify(repository, never()).delete(stuck);
        verify(repository).delete(fine);
    }

    @Test
    void doesNothingWhenNothingExpired() {
        when(repository.findTop500ByExpiresAtBefore(any())).thenReturn(List.of());
        assertThat(catalog.purgeExpired()).isZero();
        verify(storage, never()).delete(any());
    }
}
