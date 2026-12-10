package edu.neu.patternpdf.domain.trace;

import java.util.ArrayList;
import java.util.List;

/**
 * Records which design pattern the code is running right now, for the interactive Patterns demo.
 *
 * <p>A trace is bound to the current thread. When nothing is bound, {@link #step} does nothing, so ordinary
 * requests pay no cost and the domain classes stay unaware of who is watching. A demo request starts with
 * {@link #begin()}, which buffers steps until the job has an id; {@link TraceHub#attach} then hands the buffer to
 * the job, and the worker thread later continues the same trace through {@link TraceHub#bind}.
 *
 * <p>Details passed to {@code step} must be safe to show: class names, counts and option names, never option
 * values (they can be passwords).
 */
public final class Trace {

    private static final ThreadLocal<Sink> CURRENT = new ThreadLocal<>();

    private Trace() {
    }

    /** One recorded moment, stamped with the thread and time it happened on. */
    public record Step(Pattern pattern, String role, String site, String detail, String thread, long atMillis) {
    }

    /** Where steps go: first a buffer, then the job's trace. */
    interface Sink {
        void accept(Step step);
    }

    /** Closing restores whatever was bound to the thread before. */
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    /** Whether the current thread is recording. */
    public static boolean active() {
        return CURRENT.get() != null;
    }

    /**
     * Notes that {@code pattern} is doing its job here.
     *
     * @param role the part it plays, e.g. "ConcreteDecorator"
     * @param site where in the code, e.g. "OperationFactory.create"
     * @param detail what it did with this request, in one short sentence
     */
    public static void step(Pattern pattern, String role, String site, String detail) {
        Sink sink = CURRENT.get();
        if (sink != null) {
            sink.accept(new Step(pattern, role, site, detail, Thread.currentThread().getName(),
                    System.currentTimeMillis()));
        }
    }

    /** Notes that a shared, stateless object was handed out instead of a new one. */
    public static void flyweight(String site, Object shared) {
        step(Pattern.FLYWEIGHT, "Shared helper", site, "Hands out the existing " + identity(shared)
                + " instead of making a new one. It holds no job data, so every job can safely share it.");
    }

    /** Readable label such as {@code HeavyCompression (object id 3f2a1c)}; the same id means the same object. */
    public static String identity(Object object) {
        return object.getClass().getSimpleName() + " (object id "
                + Integer.toHexString(System.identityHashCode(object)) + ")";
    }

    /** Starts buffering steps on this thread until a job id is known. */
    public static Scope begin() {
        return open(new Recording());
    }

    static Scope open(Sink sink) {
        Sink previous = CURRENT.get();
        CURRENT.set(sink);
        return () -> {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        };
    }

    /** The buffer started by {@link #begin()} on this thread, if any. */
    static Recording recording() {
        return CURRENT.get() instanceof Recording recording ? recording : null;
    }

    /** Collects steps made before the job exists, then forwards later ones to the job's trace. */
    static final class Recording implements Sink {

        private final List<Step> pending = new ArrayList<>();
        private Sink target;

        @Override
        public synchronized void accept(Step step) {
            if (target != null) {
                target.accept(step);
            } else {
                pending.add(step);
            }
        }

        /** Hands over everything buffered so far, in order, and forwards whatever follows. */
        synchronized void redirectTo(Sink sink) {
            pending.forEach(sink::accept);
            pending.clear();
            target = sink;
        }
    }
}
