package edu.neu.patternpdf.domain.operation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The result of arranging pages: which source pages stay, in which order, and how far each is turned.
 * Written as {@code "3:90,1,2:270"}: page 3 turned 90°, then page 1, then page 2 turned 270°. Pages that do not
 * appear are deleted. The page organizer in the UI produces exactly this string.
 */
public record PagePlan(List<Entry> entries) {

    /** Syntax-only check, usable in bean validation before the page count is known. */
    public static final String SYNTAX = "^\\s*\\d+(:(0|90|180|270))?\\s*(,\\s*\\d+(:(0|90|180|270))?\\s*)*$";

    private static final Pattern PART = Pattern.compile("^(\\d+)(?::(\\d+))?$");

    /** One kept page: a 1-based source page and the clockwise degrees to add to it. */
    public record Entry(int page, int rotation) { }

    public PagePlan {
        entries = List.copyOf(entries);
    }

    /** Parses and checks a plan against the document's page count; each page may appear at most once. */
    public static PagePlan parse(String spec, int pageCount) {
        if (spec == null || spec.isBlank()) {
            throw new OperationException("The page plan must not be empty");
        }
        List<Entry> entries = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (String raw : spec.split(",")) {
            Entry entry = parsePart(raw.replaceAll("\\s+", ""), pageCount);
            if (!seen.add(entry.page())) {
                throw new OperationException("Page " + entry.page() + " appears more than once in the plan");
            }
            entries.add(entry);
        }
        return new PagePlan(entries);
    }

    private static Entry parsePart(String part, int pageCount) {
        Matcher m = PART.matcher(part);
        if (!m.matches()) {
            throw new OperationException("Invalid page plan entry '" + part + "'. Use a format like 3:90,1,2");
        }
        int page = Integer.parseInt(m.group(1));
        int rotation = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        if (page < 1 || page > pageCount) {
            throw new OperationException("Page " + page + " is outside the document (" + pageCount + " pages)");
        }
        if (rotation % 90 != 0 || rotation >= 360) {
            throw new OperationException("Rotation must be 0, 90, 180 or 270, got " + rotation);
        }
        return new Entry(page, rotation);
    }

    public List<Integer> pages() {
        return entries.stream().map(Entry::page).toList();
    }
}
