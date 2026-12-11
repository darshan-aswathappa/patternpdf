package edu.neu.patternpdf.api.trace;

import edu.neu.patternpdf.domain.trace.Trace;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Turns on pattern tracing for one request: a POST that carries {@code X-Demo-Trace: true}. The Patterns page
 * sends it when it runs a demo; every other request, and every other client, is untouched.
 */
@Component
public class DemoTraceFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Demo-Trace";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !"true".equalsIgnoreCase(request.getHeader(HEADER));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try (Trace.Scope ignored = Trace.begin()) {
            chain.doFilter(request, response);
        }
    }
}
