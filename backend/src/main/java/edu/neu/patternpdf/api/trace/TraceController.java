package edu.neu.patternpdf.api.trace;

import edu.neu.patternpdf.api.ClientIds;
import edu.neu.patternpdf.api.dto.TraceStepDto;
import edu.neu.patternpdf.application.PdfFacade;
import edu.neu.patternpdf.domain.trace.TraceHub;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Replays the pattern trace of a demo job, for a viewer that connected after some steps had happened. */
@RestController
@RequestMapping("/api/jobs")
public class TraceController {

    private final PdfFacade facade;
    private final TraceHub traces;

    public TraceController(PdfFacade facade, TraceHub traces) {
        this.facade = facade;
        this.traces = traces;
    }

    @Operation(summary = "Pattern trace of a job submitted with the X-Demo-Trace header (empty for other jobs)")
    @GetMapping("/{id}/trace")
    public List<TraceStepDto> trace(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                                    @PathVariable UUID id) {
        facade.getJob(ClientIds.require(clientHeader), id);
        return traces.steps(id).stream().map(TraceStepDto::from).toList();
    }
}
