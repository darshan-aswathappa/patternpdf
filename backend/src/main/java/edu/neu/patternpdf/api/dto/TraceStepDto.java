package edu.neu.patternpdf.api.dto;

import edu.neu.patternpdf.domain.event.JobEvent.PatternTraced;

/** One step of a demo job's pattern trace, as the Patterns page shows it. */
public record TraceStepDto(int seq, String pattern, String role, String site, String detail, String thread,
                           long atMillis) {

    public static TraceStepDto from(PatternTraced step) {
        return new TraceStepDto(step.seq(), step.pattern(), step.role(), step.site(), step.detail(), step.thread(),
                step.atMillis());
    }
}
