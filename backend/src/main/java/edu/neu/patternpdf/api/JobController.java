package edu.neu.patternpdf.api;

import edu.neu.patternpdf.api.dto.JobDto;
import edu.neu.patternpdf.api.dto.SubmitJobRequest;
import edu.neu.patternpdf.application.PdfFacade;
import edu.neu.patternpdf.application.PdfFacade.JobRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Submit, inspect and cancel asynchronous jobs. */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final PdfFacade facade;

    public JobController(PdfFacade facade) {
        this.facade = facade;
    }

    @Operation(summary = "Submit a single-operation job; returns immediately with the queued job")
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobDto submit(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                         @Valid @RequestBody SubmitJobRequest body) {
        JobRequest request = new JobRequest(body.type(), body.inputFileIds(), body.options());
        return JobDto.from(facade.submitJob(ClientIds.require(clientHeader), request));
    }

    @Operation(summary = "Get job status, progress and outputs")
    @GetMapping("/{id}")
    public JobDto get(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                      @PathVariable UUID id) {
        return JobDto.from(facade.getJob(ClientIds.require(clientHeader), id));
    }

    @Operation(summary = "Cancel a queued or processing job (409 otherwise)")
    @PostMapping("/{id}/cancel")
    public JobDto cancel(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                         @PathVariable UUID id) {
        return JobDto.from(facade.cancelJob(ClientIds.require(clientHeader), id));
    }
}
