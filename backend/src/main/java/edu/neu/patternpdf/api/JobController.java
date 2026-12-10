package edu.neu.patternpdf.api;

import edu.neu.patternpdf.api.dto.JobDto;
import edu.neu.patternpdf.api.dto.RerunRequest;
import edu.neu.patternpdf.api.dto.SubmitJobRequest;
import edu.neu.patternpdf.api.sse.SseJobEventListener;
import edu.neu.patternpdf.application.PdfFacade;
import edu.neu.patternpdf.application.PdfFacade.JobDetails;
import edu.neu.patternpdf.application.PdfFacade.JobRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Submit, inspect, watch and cancel asynchronous jobs. */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final PdfFacade facade;
    private final SseJobEventListener sse;

    public JobController(PdfFacade facade, SseJobEventListener sse) {
        this.facade = facade;
        this.sse = sse;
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

    @Operation(summary = "Stream job events (Server-Sent Events). Starts with a 'snapshot' of the job. "
            + "Browsers cannot set headers on EventSource, so the client id may also be passed as ?clientId=")
    @GetMapping(value = "/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                             @RequestParam(value = "clientId", required = false) String clientParam,
                             @PathVariable UUID id, HttpServletResponse response) {
        String clientId = ClientIds.require(clientHeader != null ? clientHeader : clientParam);
        facade.getJob(clientId, id);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        SseEmitter emitter = sse.open(id);
        JobDetails snapshot = facade.getJob(clientId, id);
        sse.sendSnapshot(id, emitter, JobDto.from(snapshot), snapshot.job().state().isTerminal());
        return emitter;
    }

    @Operation(summary = "Re-run a completed or failed job (single tool or pipeline) with the same inputs and options; "
            + "409 in other states. Passwords are not stored, so send them in 'secrets' keyed by secretOptions[].path")
    @PostMapping("/{id}/rerun")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobDto rerun(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                        @PathVariable UUID id, @RequestBody(required = false) RerunRequest body) {
        Map<String, String> secrets = body == null || body.secrets() == null ? Map.of() : body.secrets();
        return JobDto.from(facade.rerunJob(ClientIds.require(clientHeader), id, secrets));
    }

    @Operation(summary = "Cancel a queued or processing job (409 otherwise)")
    @PostMapping("/{id}/cancel")
    public JobDto cancel(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                         @PathVariable UUID id) {
        return JobDto.from(facade.cancelJob(ClientIds.require(clientHeader), id));
    }
}
