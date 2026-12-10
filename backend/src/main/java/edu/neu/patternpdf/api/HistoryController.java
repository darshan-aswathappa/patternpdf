package edu.neu.patternpdf.api;

import edu.neu.patternpdf.api.dto.JobDto;
import edu.neu.patternpdf.application.PdfFacade;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Past jobs of the calling client, newest first. */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final PdfFacade facade;

    public HistoryController(PdfFacade facade) {
        this.facade = facade;
    }

    @Operation(summary = "Jobs for the current X-Client-Id, newest first (single tools and pipelines)")
    @GetMapping
    public List<JobDto> history(@RequestHeader(value = ClientIds.HEADER, required = false) String clientHeader,
                                @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
        return facade.history(ClientIds.require(clientHeader), limit).stream().map(JobDto::from).toList();
    }
}
