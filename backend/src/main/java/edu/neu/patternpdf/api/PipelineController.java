package edu.neu.patternpdf.api;

import edu.neu.patternpdf.api.dto.JobDto;
import edu.neu.patternpdf.api.dto.SubmitPipelineRequest;
import edu.neu.patternpdf.application.PdfFacade;
import edu.neu.patternpdf.application.PdfFacade.PipelineRequest;
import edu.neu.patternpdf.application.PdfFacade.StepRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Submits multi-step pipelines. The resulting job is read and cancelled through {@code /api/jobs}. */
@RestController
@RequestMapping("/api/pipelines")
public class PipelineController {

    private final PdfFacade facade;

    public PipelineController(PdfFacade facade) {
        this.facade = facade;
    }

    @Operation(summary = "Submit a multi-step pipeline; output of step n feeds step n+1. Returns the queued job")
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public JobDto submit(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                         @Valid @RequestBody SubmitPipelineRequest body) {
        PipelineRequest request = new PipelineRequest(body.inputFileIds(),
                body.steps().stream().map(s -> new StepRequest(s.type(), s.options())).toList());
        return JobDto.from(facade.submitPipeline(ClientIds.require(clientHeader), request));
    }
}
