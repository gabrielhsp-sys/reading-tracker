package br.edu.unifalmg.readingtracker.service;

import br.edu.unifalmg.readingtracker.web.error.ApiException;
import br.edu.unifalmg.readingtracker.web.error.FieldMessage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Collects every invalid field of a request, so the client gets all messages at once. */
class FieldErrors {

    static final int MAX_TEXT = 300;
    static final int MAX_NOTES = 5000;

    private final List<FieldMessage> errors = new ArrayList<>();

    void add(String field, String message) {
        errors.add(new FieldMessage(field, message));
    }

    boolean has(String field) {
        return errors.stream().anyMatch(e -> e.field().equals(field));
    }

    /** Throws 400 Validation failed when at least one field is invalid. */
    void throwIfAny() {
        if (!errors.isEmpty()) {
            throw ApiException.validation(errors);
        }
    }

    // ---- small helpers shared by the services ----

    /** Trims; blank becomes null. */
    static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    void maxLength(String field, String value, int max) {
        if (value != null && value.length() > max) {
            add(field, "Use at most " + max + " characters");
        }
    }

    /** Parses a whole number; adds a message and returns null when it is not one. */
    Integer wholeNumber(String field, BigDecimal value) {
        if (value == null) {
            return null;
        }
        if (value.stripTrailingZeros().scale() > 0
                || value.compareTo(BigDecimal.valueOf(Integer.MIN_VALUE)) < 0
                || value.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            add(field, "Year must be a whole number");
            return null;
        }
        return value.intValueExact();
    }

    /** Parses YYYY-MM-DD (a real calendar date); adds a message and returns null when invalid. */
    LocalDate date(String field, String value) {
        String text = clean(value);
        if (text == null) {
            return null;
        }
        if (!text.matches("\\d{4}-\\d{2}-\\d{2}")) {
            add(field, "Enter a valid date (YYYY-MM-DD)");
            return null;
        }
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ex) {
            add(field, "Enter a valid date (YYYY-MM-DD)");
            return null;
        }
    }
}
