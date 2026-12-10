package edu.neu.patternpdf.domain.command;

import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.JobEventPublisher;
import edu.neu.patternpdf.domain.file.FileCatalog;
import edu.neu.patternpdf.domain.job.IllegalJobStateException;
import edu.neu.patternpdf.domain.job.JobService;
import edu.neu.patternpdf.domain.operation.OperationCancelledException;
import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.domain.trace.TraceHub;
import edu.neu.patternpdf.infrastructure.pdf.PdfProcessingException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;

/**
 * Pattern: Command - Role: Invoker
 * Why: Accepts {@link OperationCommand}s and runs them on the job thread pool,
 * tracking each running command
 * so it can be cancelled. It only knows the command interface - never which
 * tool is inside. From Phase 2 it
 * also publishes what happens as {@link JobEvent}s, after each state change has
 * been saved.
 */
@Component
public class JobExecutor {

    private static final Logger LOG = LoggerFactory.getLogger(JobExecutor.class);
    static final String BUSY_MESSAGE = "The server is busy right now. Please try again in a moment";
    static final String UNEXPECTED_MESSAGE = "Unexpected error while processing the file";

    private final TaskExecutor pool;
    private final JobService jobs;
    private final FileCatalog catalog;
    private final JobEventPublisher events;
    private final TraceHub traces;
    private final Map<UUID, Future<?>> running = new ConcurrentHashMap<>();

    public JobExecutor(TaskExecutor pool, JobService jobs, FileCatalog catalog, JobEventPublisher events) {
        this(pool, jobs, catalog, events, new TraceHub(events));
    }

    @Autowired
    public JobExecutor(@Qualifier("jobTaskExecutor") TaskExecutor pool, JobService jobs, FileCatalog catalog,
            JobEventPublisher events, TraceHub traces) {
        this.traces = traces;
        this.pool = pool;
        this.jobs = jobs;
        this.catalog = catalog;
        this.events = events;
    }

    /** Queues the command; returns immediately. */
    public void submit(OperationCommand command) {
        traces.attach(command.jobId());
        Trace.step(Pattern.SINGLETON, "One shared copy", "JobExecutor",
                "There is only one job runner in the whole app: " + Trace.identity(this)
                        + ". All jobs share its pool of background workers.");
        Trace.step(Pattern.COMMAND, "The runner", "JobExecutor.submit",
                "Puts the request in a queue for a background worker, without knowing which tool is inside. "
                        + "The web request can finish right away.");
        FutureTask<Void> task = new FutureTask<>(() -> run(command), null);
        running.put(command.jobId(), task);
        try {
            pool.execute(task);
        } catch (TaskRejectedException e) {
            running.remove(command.jobId());
            LOG.warn("Job {} rejected: executor saturated", command.jobId());
            jobs.fail(command.jobId(), BUSY_MESSAGE);
            events.publish(new JobEvent.JobFailed(command.jobId(), BUSY_MESSAGE));
        }
    }

    /**
     * Interrupts the command if it is queued or running. State checks happen in
     * {@code JobService.cancel}.
     */
    public void cancel(UUID jobId) {
        Future<?> future = running.remove(jobId);
        if (future != null) {
            future.cancel(true);
        }
    }

    boolean isTracked(UUID jobId) {
        return running.containsKey(jobId);
    }

    void run(OperationCommand command) {
        try (Trace.Scope ignored = traces.bind(command.jobId())) {
            runCommand(command);
        }
    }

    private void runCommand(OperationCommand command) {
        UUID jobId = command.jobId();
        try {
            jobs.start(jobId);
        } catch (IllegalJobStateException e) {
            LOG.info("Job {} not started: {}", jobId, e.getMessage());
            running.remove(jobId);
            return;
        }
        events.publish(new JobEvent.JobStarted(jobId, command.operationType()));
        try {
            Trace.step(Pattern.COMMAND, "The runner", "OperationCommand.execute",
                    "A background worker now starts the '" + command.operationType() + "' request.");
            OperationResult result = command.execute(new EventProgressReporter(jobId, events));
            List<UUID> outputs = result.outputs().stream()
                    .map(o -> catalog.registerStored(command.clientId(), o.storageKey(), o.metadata()).getId())
                    .toList();
            jobs.complete(jobId, outputs, result.cached());
            events.publish(new JobEvent.JobCompleted(jobId, outputs));
            LOG.info("Job {} ({}) completed with {} output(s){}", jobId, command.operationType(), outputs.size(),
                    result.cached() ? " from cache" : "");
        } catch (OperationCancelledException e) {
            LOG.info("Job {} stopped after cancellation", jobId);
        } catch (IllegalJobStateException e) {
            LOG.info("Job {} finished but was no longer processing: {}", jobId, e.getMessage());
        } catch (RuntimeException e) {
            recordFailure(jobId, e);
        } finally {
            running.remove(jobId);
        }
    }

    private void recordFailure(UUID jobId, RuntimeException e) {
        String message;
        if (e instanceof OperationException || e instanceof PdfProcessingException) {
            message = e.getMessage();
            LOG.info("Job {} failed: {}", jobId, message);
        } else {
            message = UNEXPECTED_MESSAGE;
            LOG.error("Job {} failed unexpectedly", jobId, e);
        }
        try {
            jobs.fail(jobId, message);
            events.publish(new JobEvent.JobFailed(jobId, message));
        } catch (IllegalJobStateException stateError) {
            LOG.info("Job {} failure not recorded: {}", jobId, stateError.getMessage());
        }
    }
}
