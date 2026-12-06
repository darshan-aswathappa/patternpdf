package edu.neu.patternpdf.application;

import edu.neu.patternpdf.domain.command.JobExecutor;
import edu.neu.patternpdf.domain.command.OperationCommand;
import edu.neu.patternpdf.domain.file.FileCatalog;
import edu.neu.patternpdf.domain.file.StoredFile;
import edu.neu.patternpdf.domain.job.Job;
import edu.neu.patternpdf.domain.job.JobService;
import edu.neu.patternpdf.domain.operation.ImagesToPdfOperation;
import edu.neu.patternpdf.domain.operation.InputFile;
import edu.neu.patternpdf.domain.operation.OperationContext;
import edu.neu.patternpdf.domain.operation.ProgressReporter;
import edu.neu.patternpdf.domain.operation.factory.ConfiguredOperation;
import edu.neu.patternpdf.domain.operation.factory.OperationFactory;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;
import edu.neu.patternpdf.domain.validation.UploadCandidate;
import edu.neu.patternpdf.domain.validation.UploadValidator;
import edu.neu.patternpdf.infrastructure.pdf.PdfEngine;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Pattern: Facade — Role: Facade
 * Why: Controllers call five intention-revealing methods. Validation chain, factory, file catalog, job state,
 * persistence and the executor stay hidden behind this one entry point.
 */
@Service
public class PdfFacade {

    private final UploadValidator validationChain;
    private final PdfEngine engine;
    private final FileCatalog catalog;
    private final OperationFactory factory;
    private final JobService jobs;
    private final JobExecutor executor;

    public PdfFacade(UploadValidator validationChain, PdfEngine engine, FileCatalog catalog, OperationFactory factory,
                     JobService jobs, JobExecutor executor) {
        this.validationChain = validationChain;
        this.engine = engine;
        this.catalog = catalog;
        this.factory = factory;
        this.jobs = jobs;
        this.executor = executor;
    }

    /** Validates every file first (all-or-nothing), then stores them. Encrypted PDFs are refused. */
    public List<StoredFile> uploadFiles(String clientId, List<UploadRequest> uploads) {
        return uploadFiles(clientId, uploads, false);
    }

    /**
     * Validates every file first (all-or-nothing), then stores them.
     *
     * @param allowEncrypted accept password-protected PDFs (only for the Remove Password tool)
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
        ConfiguredOperation configured = factory.create(request.type(), request.options());
        List<StoredFile> inputs = resolveInputs(clientId, request.inputFileIds(), configured.descriptor());
        Job job = jobs.queue(clientId, request.type(), configured.persistableOptions(), request.inputFileIds());
        OperationContext context = new OperationContext(inputs.stream().map(InputFile::from).toList(),
                configured.options(), clientId, ProgressReporter.NO_OP);
        executor.submit(new OperationCommand(job.getId(), configured.operation(), context));
        return getJob(clientId, job.getId());
    }

    public JobDetails getJob(String clientId, UUID jobId) {
        return details(clientId, jobs.get(clientId, jobId));
    }

    public JobDetails cancelJob(String clientId, UUID jobId) {
        Job job = jobs.cancel(clientId, jobId);
        executor.cancel(jobId);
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
        return new JobDetails(job, outputs);
    }

    /** One file of a multipart upload. */
    public record UploadRequest(String originalName, String contentType, byte[] content) { }

    /** A request to run a single tool. */
    public record JobRequest(String type, List<UUID> inputFileIds, Map<String, Object> options) {
        public JobRequest {
            inputFileIds = List.copyOf(inputFileIds);
            options = options == null ? Map.of() : options;
        }
    }

    /** File metadata plus content. */
    public record FileDownload(StoredFile file, byte[] content) { }

    /** A job with its resolved output files. */
    public record JobDetails(Job job, List<StoredFile> outputs) { }
}
