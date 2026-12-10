package edu.neu.patternpdf.domain.operation.options;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PagePlan;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** The page plan produced by the organizer, e.g. {@code 3:90,1,2}; pages left out are deleted. */
public record OrganizeOptions(
        @NotBlank @Pattern(regexp = PagePlan.SYNTAX, message = "must look like 3:90,1,2") String plan)
        implements OperationOptions {
}
