package edu.neu.patternpdf.api.dto;

import java.util.Map;

/** Optional body of {@code POST /api/jobs/{id}/rerun}: passwords keyed by the job's {@code secretOptions[].path}. */
public record RerunRequest(Map<String, String> secrets) {

    @Override
    public String toString() {
        return "RerunRequest[secrets=" + (secrets == null ? 0 : secrets.size()) + "]";
    }
}
