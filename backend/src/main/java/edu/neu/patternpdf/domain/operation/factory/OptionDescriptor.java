package edu.neu.patternpdf.domain.operation.factory;

import java.util.Arrays;
import java.util.List;

/** One form field of a tool's options schema. */
public record OptionDescriptor(String name, String label, Kind kind, boolean required, String defaultValue,
                               List<Choice> choices, String help, VisibleWhen visibleWhen) {

    public OptionDescriptor {
        choices = List.copyOf(choices);
    }

    /** Widget kind. {@code PASSWORD} values are secret: they are never persisted or echoed back. */
    public enum Kind { SELECT, NUMBER, TEXT, PASSWORD }

    /** A selectable value. */
    public record Choice(String value, String label) { }

    /** Show this field only when another option has the given value. */
    public record VisibleWhen(String option, String equals) { }

    public static OptionDescriptor select(String name, String label, String defaultValue, Choice... choices) {
        return new OptionDescriptor(name, label, Kind.SELECT, true, defaultValue, Arrays.asList(choices), null, null);
    }

    public static OptionDescriptor text(String name, String label, boolean required, String help) {
        return new OptionDescriptor(name, label, Kind.TEXT, required, null, List.of(), help, null);
    }

    public static OptionDescriptor password(String name, String label, boolean required, String help) {
        return new OptionDescriptor(name, label, Kind.PASSWORD, required, null, List.of(), help, null);
    }

    public static OptionDescriptor number(String name, String label, String defaultValue, String help) {
        return new OptionDescriptor(name, label, Kind.NUMBER, true, defaultValue, List.of(), help, null);
    }

    public static Choice choice(String value, String label) {
        return new Choice(value, label);
    }

    public OptionDescriptor visibleWhen(String option, String equals) {
        return new OptionDescriptor(name, label, kind, required, defaultValue, choices, help,
                new VisibleWhen(option, equals));
    }

    public boolean isSecret() {
        return kind == Kind.PASSWORD;
    }

    /** Whether the field applies given the other submitted values. */
    public boolean isVisible(java.util.Map<String, Object> values) {
        if (visibleWhen == null) {
            return true;
        }
        Object actual = values.get(visibleWhen.option());
        return actual != null && visibleWhen.equals().equals(String.valueOf(actual));
    }
}
