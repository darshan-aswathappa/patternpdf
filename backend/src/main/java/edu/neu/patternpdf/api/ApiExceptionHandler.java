package edu.neu.patternpdf.api;

import edu.neu.patternpdf.application.InvalidRequestException;
import edu.neu.patternpdf.domain.file.FileNotFoundException;
import edu.neu.patternpdf.domain.job.IllegalJobStateException;
import edu.neu.patternpdf.domain.job.JobNotFoundException;
import edu.neu.patternpdf.domain.operation.factory.InvalidOptionsException;
import edu.neu.patternpdf.domain.operation.factory.UnknownOperationException;
import edu.neu.patternpdf.domain.pipeline.InvalidPipelineException;
import edu.neu.patternpdf.domain.validation.UploadRejectedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Maps domain exceptions to RFC 7807 {@link ProblemDetail} responses. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(UploadRejectedException.class)
    ProblemDetail uploadRejected(UploadRejectedException e) {
        ProblemDetail problem = problem(HttpStatus.UNPROCESSABLE_ENTITY, "Upload rejected", e.getMessage());
        problem.setProperty("validator", e.validator());
        problem.setProperty("fileName", e.fileName());
        return problem;
    }

    @ExceptionHandler(IllegalJobStateException.class)
    ProblemDetail illegalState(IllegalJobStateException e) {
        ProblemDetail problem = problem(HttpStatus.CONFLICT, "Action not allowed in current job state", e.getMessage());
        problem.setProperty("jobStatus", e.status().name());
        return problem;
    }

    @ExceptionHandler({FileNotFoundException.class, JobNotFoundException.class})
    ProblemDetail notFound(RuntimeException e) {
        return problem(HttpStatus.NOT_FOUND, "Not found", e.getMessage());
    }

    @ExceptionHandler(InvalidOptionsException.class)
    ProblemDetail invalidOptions(InvalidOptionsException e) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid options", e.getMessage());
        problem.setProperty("violations", e.violations());
        return problem;
    }

    @ExceptionHandler(InvalidPipelineException.class)
    ProblemDetail invalidPipeline(InvalidPipelineException e) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid pipeline", e.getMessage());
        problem.setProperty("step", e.step());
        return problem;
    }

    @ExceptionHandler({UnknownOperationException.class, InvalidRequestException.class,
        ClientIds.InvalidClientIdException.class})
    ProblemDetail badRequest(RuntimeException e) {
        return problem(HttpStatus.BAD_REQUEST, "Bad request", e.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = problem(HttpStatus.PAYLOAD_TOO_LARGE, "Upload too large",
                "The upload exceeds the size limit (50 MB per file, 200 MB per request)");
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(body);
    }

    @ExceptionHandler(RuntimeException.class)
    ProblemDetail unexpected(RuntimeException e) {
        LOG.error("Unhandled error", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", "Something went wrong on our side");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
