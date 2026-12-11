package edu.neu.patternpdf.domain.operation.factory;

import edu.neu.patternpdf.domain.operation.OperationOptions;
import edu.neu.patternpdf.domain.operation.PdfOperation;
import edu.neu.patternpdf.domain.trace.Pattern;
import edu.neu.patternpdf.domain.trace.Trace;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Pattern: Factory (registry of Factory Methods) - Role: Client-facing factory
 * Why: Turns {@code {type, options}} from an API request into a ready
 * {@link PdfOperation} with typed
 * options. Providers register themselves as Spring beans; this class never
 * changes when a tool is added.
 * The same registry backs {@code GET /api/tools}. From Phase 2 each created
 * operation is passed through an
 * {@link OperationWrapper}, which adds the configured decorators and the
 * caching proxy.
 */
@Component
public class OperationFactory {

    private final Map<String, OperationProvider<?>> providers;
    private final List<OperationProvider<?>> ordered;
    private final OptionsBinder binder;
    private final OperationWrapper wrapper;

    /** A factory that hands out plain, unwrapped operations. */
    public OperationFactory(List<OperationProvider<?>> providers, OptionsBinder binder) {
        this(providers, binder, OperationWrapper.NONE);
    }

    @Autowired
    public OperationFactory(List<OperationProvider<?>> providers, OptionsBinder binder, OperationWrapper wrapper) {
        Map<String, OperationProvider<?>> byType = new LinkedHashMap<>();
        providers.stream()
                .sorted(Comparator.comparing(OperationFactory::orderOf))
                .forEach(p -> {
                    if (byType.putIfAbsent(p.type(), p) != null) {
                        throw new IllegalStateException("Duplicate operation provider for type " + p.type());
                    }
                });
        this.providers = Map.copyOf(byType);
        this.binder = binder;
        this.wrapper = wrapper;
        this.ordered = List.copyOf(byType.values());
    }

    public ConfiguredOperation create(String type, Map<String, Object> rawOptions) {
        Trace.step(Pattern.SINGLETON, "One shared copy", "OperationFactory",
                "There is only one factory in the whole app: " + Trace.identity(this)
                        + ". Every request is served by this same object.");
        return configure(provider(type), rawOptions);
    }

    public ToolDescriptor descriptor(String type) {
        return provider(type).descriptor();
    }

    public List<ToolDescriptor> descriptors() {
        return ordered.stream().map(OperationProvider::descriptor).toList();
    }

    private OperationProvider<?> provider(String type) {
        OperationProvider<?> provider = type == null ? null : providers.get(type);
        if (provider == null) {
            throw new UnknownOperationException(type);
        }
        return provider;
    }

    private <O extends OperationOptions> ConfiguredOperation configure(OperationProvider<O> provider,
            Map<String, Object> rawOptions) {
        ToolDescriptor descriptor = provider.descriptor();
        Map<String, Object> normalized = binder.normalize(descriptor, rawOptions);
        O options = binder.bind(descriptor, normalized, provider.optionsType());
        PdfOperation created = provider.create(options);
        Trace.step(Pattern.FACTORY, "The factory", "OperationFactory.create",
                "Asked for '" + descriptor.type() + "', the factory picks " + provider.getClass().getSimpleName()
                        + ", which builds a " + created.getClass().getSimpleName()
                        + ". The factory never names the tool classes itself, so a new tool needs no change here.");
        PdfOperation operation = wrapper.wrap(created, options);
        return new ConfiguredOperation(operation, options, descriptor, normalized);
    }

    private static int orderOf(OperationProvider<?> provider) {
        List<String> preferred = List.of("merge", "split", "rotate", "compress", "pdf-to-images", "images-to-pdf",
                "watermark", "page-numbers", "encrypt", "remove-password", "extract-text", "organize", "scan-metadata",
                "strip-metadata");
        int index = preferred.indexOf(provider.type());
        return index < 0 ? preferred.size() : index;
    }
}
