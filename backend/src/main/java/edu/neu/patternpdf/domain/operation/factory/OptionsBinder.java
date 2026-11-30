package edu.neu.patternpdf.domain.operation.factory;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Turns the loosely-typed {@code options} map of a request into an immutable, validated options record.
 * Defaults come from the tool descriptor; options hidden by {@code visibleWhen} are dropped.
 */
@Component
public class OptionsBinder {

    private final ObjectMapper mapper;
    private final Validator validator;

    public OptionsBinder(ObjectMapper mapper, Validator validator) {
        this.mapper = mapper.copy().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        this.validator = validator;
    }

    public Map<String, Object> normalize(ToolDescriptor descriptor, Map<String, Object> raw) {
        Map<String, Object> merged = new LinkedHashMap<>();
        for (OptionDescriptor option : descriptor.options()) {
            if (option.defaultValue() != null) {
                merged.put(option.name(), option.defaultValue());
            }
        }
        if (raw != null) {
            raw.forEach((key, value) -> {
                if (value != null && !(value instanceof String s && s.isBlank())) {
                    merged.put(key, value);
                }
            });
        }
        Map<String, Object> visible = new LinkedHashMap<>();
        for (OptionDescriptor option : descriptor.options()) {
            if (merged.containsKey(option.name()) && option.isVisible(merged)) {
                visible.put(option.name(), merged.get(option.name()));
            }
        }
        merged.keySet().stream()
                .filter(key -> descriptor.options().stream().noneMatch(o -> o.name().equals(key)))
                .findFirst()
                .ifPresent(unknown -> {
                    throw new InvalidOptionsException(descriptor.type(), List.of("unknown option '" + unknown + "'"));
                });
        return visible;
    }

    public <O> O bind(ToolDescriptor descriptor, Map<String, Object> normalized, Class<O> type) {
        O options;
        try {
            options = mapper.convertValue(normalized, type);
        } catch (IllegalArgumentException e) {
            throw new InvalidOptionsException(descriptor.type(), List.of(rootMessage(e)));
        }
        Set<ConstraintViolation<O>> violations = validator.validate(options);
        if (!violations.isEmpty()) {
            List<String> messages = violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted()
                    .toList();
            throw new InvalidOptionsException(descriptor.type(), messages);
        }
        return options;
    }

    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? "invalid value" : root.getMessage();
        int newline = message.indexOf('\n');
        return newline > 0 ? message.substring(0, newline) : message;
    }
}
