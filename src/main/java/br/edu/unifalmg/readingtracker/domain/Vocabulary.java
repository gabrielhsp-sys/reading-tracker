package br.edu.unifalmg.readingtracker.domain;

import java.util.List;

/**
 * Controlled values of the domain model (assignment, Section 4).
 * Stored and returned with exactly this spelling, the same used by the frontend (js/domain.js).
 */
public final class Vocabulary {

    public static final List<String> FORMS = List.of(
            "Novel", "Novella", "Short Story", "Short Story Collection", "Play",
            "Essay", "Treatise", "Diary", "Graphic Novel");

    public static final List<String> MODES = List.of("Prose", "Drama", "Poetry", "Sequential Art");

    public static final List<String> CONTENTS = List.of("Fiction", "Non-fiction");

    public static final String WANT_TO_READ = "Want to read";
    public static final String READING = "Reading";
    public static final String PAUSED = "Paused";
    public static final String READ = "Read";
    public static final String ABANDONED = "Abandoned";

    public static final List<String> STATUSES = List.of(WANT_TO_READ, READING, PAUSED, READ, ABANDONED);

    public static final List<String> PRIORITIES = List.of("Low", "Medium", "High");

    private Vocabulary() {
    }

    /** Year read: required for Read, optional for Abandoned, not allowed otherwise. */
    public static boolean requiresYearRead(String status) {
        return READ.equals(status);
    }

    public static boolean allowsYearRead(String status) {
        return READ.equals(status) || ABANDONED.equals(status);
    }

    public static boolean allowsGrade(String status) {
        return READ.equals(status) || ABANDONED.equals(status);
    }

    public static boolean allowsPriority(String status) {
        return WANT_TO_READ.equals(status);
    }
}
