package edu.neu.patternpdf.application;

import edu.neu.patternpdf.domain.command.CommandAssembler;
import edu.neu.patternpdf.domain.command.CommandSpec;
import edu.neu.patternpdf.domain.command.JobExecutor;
import edu.neu.patternpdf.domain.command.OperationCommand;
import edu.neu.patternpdf.domain.command.PreparedCommand;
import edu.neu.patternpdf.domain.command.SecretField;
import edu.neu.patternpdf.domain.event.JobEvent;
import edu.neu.patternpdf.domain.event.JobEventPublisher;
import edu.neu.patternpdf.domain.file.FileCatalog;
import edu.neu.patternpdf.domain.file.StoredFile;
import edu.neu.patternpdf.domain.job.Job;
import edu.neu.patternpdf.domain.job.JobService;
import edu.neu.patternpdf.domain.operation.ImagesToPdfOperation;
import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.ProgressReporter;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;
import edu.neu.patternpdf.domain.pipeline.PipelineOptions;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import edu.neu.patternpdf.domain.validation.UploadCandidate;
import edu.neu.patternpdf.domain.validation.UploadValidator;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Pattern: Facade - Role: Facade
 * Why: Controllers call a few intention-revealing methods. Validation chain,
 * factory, pipeline builder, file
 * catalog, job state, persistence and the executor stay hidden behind this one
 * entry point. New jobs, pipelines
 * and re-runs all go through the same {@link #enqueue} path.
 */
@Service
public class PdfFacade {

    private final UploadValidator validationChain;
    private final PdfEngine engine;
    private final FileCatalog catalog;
    private final OperationFactory factory;
    private final JobService jobs;
    private final JobExecutor executor;
    private final CommandAssembler commands;
    private final JobEventPublisher events;

    public PdfFacade(UploadValidator validationChain, PdfEngine engine, FileCatalog catalog, OperationFactory factory,
            JobService jobs, JobExecutor executor, CommandAssembler commands, JobEventPublisher events) {
        this.validationChain = validationChain;
        this.engine = engine;
        this.catalog = catalog;
        this.factory = factory;
        this.jobs = jobs;
        this.executor = executor;
        this.commands = commands;
        this.events = events;
    }

    /**
     * Validates every file first (all-or-nothing), then stores them. Encrypted PDFs
     * are refused.
     */
    public List<StoredFile> uploadFiles(String clientId, List<UploadRequest> uploads) {
        return uploadFiles(clientId, uploads, false);
    }

    /**
     * Validates every file first (all-or-nothing), then stores them.
     *
     * @param allowEncrypted accept password-protected PDFs (only for the Remove
     *                       Password tool)
     */
    public List<StoredFile> uploadFiles(String clientId, List<UploadRequest> uploads, boolean allowEncrypted) {
        if (uploads.isEmpty()) {
            throw new InvalidRequestException("No files were uploaded");
        }
        List<UploadCandidate> candidates = uploads.stream()
                .map(u -> new UploadCandidate(u.originalName(), u.contentType(), u.content(), allowEncrypted))
                .toList();
        candidates.forEach(validationChain::validate);
        return candidates.stream()
                .map(c -> catalog.register(clientId, c.originalName(), c.detectedType().contentType(), c.content(),
                        knownPageCount(c)))
                .toList();
    }

    private Integer knownPageCount(UploadCandidate candidate) {
        if (!candidate.isPdf() || candidate.inspection(engine).encrypted()) {
            return null;
        }
        return candidate.inspection(engine).pageCount();
    }

    public FileDownload downloadFile(String clientId, UUID fileId) {
        StoredFile file = catalog.get(clientId, fileId);
        return new FileDownload(file, catalog.read(file));
    }

    public List<ToolDescriptor> listTools() {
        return factory.descriptors();
    }

    public JobDetails submitJob(String clientId, JobRequest request) {
        Trace.step(Pattern.FACADE, "Front desk", "PdfFacade.submitJob",
                "The web layer makes one simple call. Behind it, this class checks the request, builds the '"
                        + request.type() + "' tool, saves the job and starts it.");
        return enqueue(clientId, CommandSpec.single(request.type(), request.inputFileIds(), request.options()),
                Map.of(), null);
    }

    /** Builds and validates the whole pipeline first, then queues it as one job. */
    public JobDetails submitPipeline(String clientId, PipelineRequest request) {
        Trace.step(Pattern.FACADE, "Front desk", "PdfFacade.submitPipeline",
                "One simple call for a " + request.steps().size() + "-step pipeline. Building, saving and starting it "
                        + "all happen out of sight behind this class.");
        List<PipelineOptions.Step> steps = request.steps().stream()
                .map(step -> new PipelineOptions.Step(step.type(), step.options()))
                .toList();
        return enqueue(clientId, CommandSpec.pipeline(request.inputFileIds(), steps), Map.of(), null);
    }

    /**
     * Re-submits a completed or failed job with the same inputs and options. The
     * command is rebuilt from the
     * job row; passwords were never stored, so they come in {@code secrets} (see
     * {@link JobDetails#secrets()}).
     */
    public JobDetails rerunJob(String clientId, UUID jobId, Map<String, String> secrets) {
        Trace.step(Pattern.FACADE, "Front desk", "PdfFacade.rerunJob",
                "One simple call re-runs a finished job. This class finds the old job and sends it down the same "
                        + "path as a new one.");
        Job original = jobs.get(clientId, jobId);
        original.checkRerun();
        Trace.step(Pattern.PROTOTYPE, "Copy of a saved request", "CommandSpec.fromJob",
                "The new request is a copy of the saved '" + original.getType() + "' job (same tool, "
                        + original.getInputFileIds().size() + " file(s), same settings) instead of being built from scratch.");
        CommandSpec spec = CommandSpec.fromJob(original);
        Set<String> known = commands.secretFields(spec).stream().map(SecretField::path).collect(Collectors.toSet());
        secrets.keySet().stream().filter(path -> !known.contains(path)).findFirst().ifPresent(path -> {
            throw new InvalidRequestException("This job has no password field '" + path + "'");
        });
        return enqueue(clientId, spec, secrets, original.getId());
    }

    /**
     * The client's most recent jobs, newest first, with whatever output files still
     * exist.
     */
    public List<JobDetails> history(String clientId, int limit) {
        List<Job> recent = jobs.history(clientId, limit);
        List<UUID> outputIds = recent.stream().flatMap(job -> job.getOutputFileIds().stream()).toList();
        Map<UUID, StoredFile> files = catalog.findExisting(clientId, outputIds);
        List<JobDetails> details = new ArrayList<>();
        for (Job job : recent) {
            List<StoredFile> outputs = job.getOutputFileIds().stream().filter(files::containsKey).map(files::get)
                    .toList();
            details.add(new JobDetails(job, outputs, commands.secretFields(CommandSpec.fromJob(job))));
        }
        return details;
    }

    /**
     * The single path for every new job: validate, resolve inputs, save the
     * command, run it.
     */
    private JobDetails enqueue(String clientId, CommandSpec spec, Map<String, String> secrets, UUID rerunOf) {
        PreparedCommand prepared = commands.prepare(spec, secrets);
        List<StoredFile> inputs = resolveInputs(clientId, spec.inputFileIds(), prepared.inputTool());
        CommandSpec stored = prepared.spec();
        Job job = jobs.queue(clientId, stored.type(), stored.options(), stored.inputFileIds(), rerunOf);
        OperationContext context = new OperationContext(inputs.stream().map(InputFile::from).toList(),
                prepared.options(), clientId, ProgressReporter.NO_OP);
        OperationCommand command = new OperationCommand(job.getId(), prepared.operation(), context, stored);
        Trace.step(Pattern.COMMAND, "The request as an object", "OperationCommand",
                "Your request ('" + stored.type() + "' on " + inputs.size() + " file(s)) is now an object of its own, "
                        + "so it can wait in a queue, be cancelled, and be saved with the job.");
        executor.submit(command);
        return getJob(clientId, job.getId());
    }

    public JobDetails getJob(String clientId, UUID jobId) {
        return details(clientId, jobs.get(clientId, jobId));
    }

    public JobDetails cancelJob(String clientId, UUID jobId) {
        Job job = jobs.cancel(clientId, jobId);
        executor.cancel(jobId);
        events.publish(new JobEvent.JobCancelled(jobId));
        return details(clientId, job);
    }

    private List<StoredFile> resolveInputs(String clientId, List<UUID> ids, ToolDescriptor tool) {
        if (ids.size() < tool.minInputs() || ids.size() > tool.maxInputs()) {
            String expected = tool.minInputs() == tool.maxInputs()
                    ? "exactly " + tool.minInputs()
                    : "between " + tool.minInputs() + " and " + tool.maxInputs();
            throw new InvalidRequestException(tool.name() + " needs " + expected + " file(s), got " + ids.size());
        }
        List<StoredFile> files = catalog.getAll(clientId, ids);
        for (StoredFile file : files) {
            boolean ok = switch (tool.inputKind()) {
                case PDF, PROTECTED_PDF -> file.isPdf();
                case IMAGE -> ImagesToPdfOperation.IMAGE_TYPES.contains(file.getContentType());
            };
            if (!ok) {
                String kind = tool.inputKind() == ToolDescriptor.InputKind.IMAGE ? "JPG or PNG" : "PDF";
                throw new InvalidRequestException(tool.name() + " only accepts " + kind + " files, but "
                        + file.getOriginalName() + " is not one");
            }
        }
        return files;
    }

    private JobDetails details(String clientId, Job job) {
        List<StoredFile> outputs = job.getOutputFileIds().isEmpty()
                ? List.of()
                : catalog.getAll(clientId, job.getOutputFileIds());
        return new JobDetails(job, outputs, commands.secretFields(CommandSpec.fromJob(job)));
    }

    /** One file of a multipart upload. */
    public record UploadRequest(String originalName, String contentType, byte[] content) {
    }

    /** A request to run a single tool. */
    public record JobRequest(String type, List<UUID> inputFileIds, Map<String, Object> options) {
        public JobRequest {
            inputFileIds = List.copyOf(inputFileIds);
            options = options == null ? Map.of() : options;
        }
    }

    /** A request to run several tools in a row as one job. */
    public record PipelineRequest(List<UUID> inputFileIds, List<StepRequest> steps) {
        public PipelineRequest {
            inputFileIds = List.copyOf(inputFileIds);
            steps = List.copyOf(steps);
        }
    }

    /** One step of a pipeline request. */
    public record StepRequest(String type, Map<String, Object> options) {
        public StepRequest {
            options = options == null ? Map.of() : options;
        }
    }

    /** File metadata plus content. */
    public record FileDownload(StoredFile file, byte[] content) {
    }

    /**
     * A job with its resolved output files and the passwords a re-run would need.
     */
    public record JobDetails(Job job, List<StoredFile> outputs, List<SecretField> secrets) {
        public JobDetails {
            outputs = List.copyOf(outputs);
            secrets = List.copyOf(secrets);
        }

        public JobDetails(Job job, List<StoredFile> outputs) {
            this(job, outputs, List.of());
        }
    }
}
