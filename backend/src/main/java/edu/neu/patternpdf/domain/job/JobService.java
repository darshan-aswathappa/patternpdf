package edu.neu.patternpdf.domain.job;

import edu.neu.patternpdf.infrastructure.persistence.JobRepository;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional lifecycle around {@link Job}. Every transition locks the row, so the worker thread and a
 * concurrent cancel request cannot interleave; the state objects decide whether the transition is legal.
 */
@Service
public class JobService {

    private final JobRepository repository;
    private final Clock clock;

    public JobService(JobRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public Job queue(String clientId, String type, Map<String, Object> options, List<UUID> inputFileIds) {
        return repository.save(Job.queue(clientId, type, options, inputFileIds, clock.instant()));
    }

    /** Queues a job, optionally as a re-run of another one. */
    @Transactional
    public Job queue(String clientId, String type, Map<String, Object> options, List<UUID> inputFileIds,
                     UUID rerunOf) {
        return repository.save(Job.queue(clientId, type, options, inputFileIds, rerunOf, clock.instant()));
    }

    /** The client's most recent jobs, newest first. */
    @Transactional(readOnly = true)
    public List<Job> history(String clientId, int limit) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public Job get(String clientId, UUID id) {
        return repository.findByIdAndClientId(id, clientId).orElseThrow(() -> new JobNotFoundException(id));
    }

    @Transactional
    public Job cancel(String clientId, UUID id) {
        Job job = repository.findByIdAndClientIdForUpdate(id, clientId).orElseThrow(() -> new JobNotFoundException(id));
        job.cancel(clock.instant());
        return job;
    }

    @Transactional
    public void start(UUID id) {
        mutate(id, job -> job.start(clock.instant()));
    }

    @Transactional
    public void reportProgress(UUID id, int percent) {
        reportProgress(id, percent, null, null, null);
    }

    /** Progress plus, for pipelines, the running step. Ignored once the job has left PROCESSING. */
    @Transactional
    public void reportProgress(UUID id, int percent, Integer step, Integer totalSteps, String stepType) {
        mutate(id, job -> {
            if (job.getStatus() == JobStatus.PROCESSING) {
                job.reportProgress(percent);
                if (step != null && totalSteps != null) {
                    job.reportStep(step, totalSteps, stepType);
                }
            }
        });
    }

    @Transactional
    public void complete(UUID id, List<UUID> outputFileIds) {
        complete(id, outputFileIds, false);
    }

    @Transactional
    public void complete(UUID id, List<UUID> outputFileIds, boolean cached) {
        mutate(id, job -> job.complete(outputFileIds, cached, clock.instant()));
    }

    @Transactional
    public void fail(UUID id, String message) {
        mutate(id, job -> job.fail(message, clock.instant()));
    }

    private void mutate(UUID id, Consumer<Job> change) {
        Job job = repository.findByIdForUpdate(id).orElseThrow(() -> new JobNotFoundException(id));
        change.accept(job);
    }
}
