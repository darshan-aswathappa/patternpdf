package edu.neu.patternpdf.api;

import edu.neu.patternpdf.application.PdfFacade;
import edu.neu.patternpdf.domain.operation.factory.ToolDescriptor;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lists the registered tools and their option schemas; drives the UI. */
@RestController
@RequestMapping("/api/tools")
public class ToolController {

    private final PdfFacade facade;

    public ToolController(PdfFacade facade) {
        this.facade = facade;
    }

    @Operation(summary = "List available tools and their option schemas")
    @GetMapping
    public List<ToolDescriptor> list() {
        return facade.listTools();
    }
}
