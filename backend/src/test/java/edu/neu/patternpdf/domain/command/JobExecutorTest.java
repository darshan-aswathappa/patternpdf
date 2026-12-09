package edu.neu.patternpdf.domain.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.JobEventListener;
import edu.neu.patternpdf.domain.event.JobEventPublisher;
import edu.neu.patternpdf.domain.file.FileCatalog;
import edu.neu.patternpdf.domain.file.FileMetadata;
import edu.neu.patternpdf.domain.file.StoredFile;
import edu.neu.patternpdf.domain.job.IllegalJobStateException;
import edu.neu.patternpdf.domain.job.JobService;
import edu.neu.patternpdf.domain.job.JobStatus;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.OperationException;
import edu.neu.patternpdf.domain.operation.OperationResult;
import edu.neu.patternpdf.domain.operation.OutputArtifact;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.operation.options.MergeOptions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;

class JobExecutorTest {

    private final JobService jobs = mock(JobService.class);
    private final FileCatalog catalog = mock(FileCatalog.class);
    private final UUID jobId = UUID.randomUUID();
    private final List<JobEvent> events = new ArrayList<>();
    private final OperationContext context = new OperationContext(List.of(), new MergeOptions(), "client", null);

    /** Records published events; listeners are not needed here. */
    private JobEventPublisher publisher() {
        return new JobEventPublisher() {
            @Override
            public void subscribe(JobEventListener listener) {
            }

            @Override
            public void unsubscribe(JobEventListener listener) {
            }

            @Override
            public void publish(JobEvent event) {
                events.add(event);
            }
        };
    }

    private OperationCommand command(PdfOperation operation) {
        return new OperationCommand(jobId, operation, context);
    }

    private static PdfOperation returning(OperationResult result) {
        return new PdfOperation() {
            @Override
            public String type() {
                return "fake";
            }

            @Override
            public OperationResult apply(OperationContext ctx) {
                ctx.progress().report(50);
                return result;
            }
        };
    }

    private static PdfOperation throwing(RuntimeException error) {
        return new PdfOperation() {
            @Override
            public String type() {
                return "fake";
            }

            @Override
            public OperationResult apply(OperationContext ctx) {
                throw error;
            }
        };
    }

    @Test
    void runsCommandAndRecordsOutputs() {
        FileMetadata meta = new FileMetadata("out.pdf", "application/pdf", 10, 1, "a".repeat(64));
        StoredFile stored = StoredFile.create(meta, "client", "key", Instant.now(), Instant.now());
        when(catalog.registerStored("client", "key", meta)).thenReturn(stored);
        JobExecutor executor = new JobExecutor(new SyncTaskExecutor(), jobs, catalog, publisher());

        executor.submit(command(returning(OperationResult.of(new OutputArtifact("key", meta)))));

        verify(jobs).start(jobId);
        assertThat(events).extracting(JobEvent::name).containsExactly("started", "progress", "completed");
        assertThat(events.get(1)).isEqualTo(new JobEvent.JobProgress(jobId, 50, null, null, null));
        assertThat(events.get(2)).isEqualTo(new JobEvent.JobCompleted(jobId, List.of(stored.getId())));
        verify(jobs).complete(jobId, List.of(stored.getId()), false);
        assertThat(executor.isTracked(jobId)).isFalse();
    }

    @Test
    void userFacingErrorsBecomeTheJobErrorMessage() {
        JobExecutor executor = new JobExecutor(new SyncTaskExecutor(), jobs, catalog, publisher());
        executor.submit(command(throwing(new OperationException("Page range '9' exceeds"))));
        verify(jobs).fail(jobId, "Page range '9' exceeds");
    }

    @Test
    void unexpectedErrorsAreHiddenBehindGenericMessage() {
        JobExecutor executor = new JobExecutor(new SyncTaskExecutor(), jobs, catalog, publisher());
        executor.submit(command(throwing(new NullPointerException("internal detail"))));
        verify(jobs).fail(jobId, JobExecutor.UNEXPECTED_MESSAGE);
    }

    @Test
    void doesNotRunCommandWhenJobWasCancelledBeforeStart() {
        doThrow(new IllegalJobStateException(JobStatus.CANCELLED, "cancelled")).when(jobs).start(jobId);
        JobExecutor executor = new JobExecutor(new SyncTaskExecutor(), jobs, catalog, publisher());
        executor.submit(command(throwing(new IllegalStateException("must not run"))));
        verify(jobs, never()).complete(any(), any(), anyBoolean());
        verify(jobs, never()).fail(any(), any());
    }

    @Test
    void lateCompletionAfterCancelIsIgnored() {
        doThrow(new IllegalJobStateException(JobStatus.CANCELLED, "cancelled")).when(jobs).complete(eq(jobId), any(), anyBoolean());
        JobExecutor executor = new JobExecutor(new SyncTaskExecutor(), jobs, catalog, publisher());
        executor.submit(command(returning(OperationResult.of())));
        verify(jobs, never()).fail(any(), any());
    }

    @Test
    void saturatedPoolFailsTheJobImmediately() {
        TaskExecutor full = task -> {
            throw new TaskRejectedException("full");
        };
        JobExecutor executor = new JobExecutor(full, jobs, catalog, publisher());
        executor.submit(command(returning(OperationResult.of())));
        verify(jobs).fail(jobId, JobExecutor.BUSY_MESSAGE);
        verify(jobs, never()).start(any());
        assertThat(executor.isTracked(jobId)).isFalse();
    }

    @Test
    void cancelInterruptsQueuedCommand() {
        List<Runnable> queue = new java.util.ArrayList<>();
        JobExecutor executor = new JobExecutor(queue::add, jobs, catalog, publisher());
        executor.submit(command(returning(OperationResult.of())));
        assertThat(executor.isTracked(jobId)).isTrue();

        executor.cancel(jobId);
        queue.get(0).run();

        assertThat(executor.isTracked(jobId)).isFalse();
        verify(jobs, never()).start(any());
        assertThat(events).isEmpty();
    }
}
