package edu.neu.patternpdf.domain.file;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled task that deletes uploaded files and job outputs once their 24-hour lifetime is over. Job rows stay, so
 * History keeps listing the job and shows that its outputs have expired.
 */
@Component
public class FileExpiryJob {

    private static final Logger LOG = LoggerFactory.getLogger(FileExpiryJob.class);

    private final FileCatalog catalog;

    public FileExpiryJob(FileCatalog catalog) {
        this.catalog = catalog;
    }

    @Scheduled(initialDelayString = "${patternpdf.files.cleanup-delay:PT1M}",
            fixedDelayString = "${patternpdf.files.cleanup-interval:PT15M}")
    public void run() {
        int batch;
        int total = 0;
        do {
            batch = catalog.purgeExpired();
            total += batch;
        } while (batch >= FileCatalog.PURGE_BATCH);
        if (total > 0) {
            LOG.info("Purged {} expired file(s)", total);
        }
    }
}
