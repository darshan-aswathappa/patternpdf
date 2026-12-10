package edu.neu.patternpdf.domain.trace;

import java.util.Locale;

/**
 * The design patterns the live demo can show. {@link #id()} is the key the browser's pattern catalog uses,
 * so the two lists must change together.
 */
public enum Pattern {
    SINGLETON,
    FACTORY,
    BUILDER,
    PROTOTYPE,
    FLYWEIGHT,
    ADAPTER,
    DECORATOR,
    COMPOSITE,
    BRIDGE,
    FACADE,
    STRATEGY,
    COMMAND,
    TEMPLATE_METHOD,
    STATE,
    OBSERVER;

    /** Stable lower-case key, e.g. {@code template-method}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
