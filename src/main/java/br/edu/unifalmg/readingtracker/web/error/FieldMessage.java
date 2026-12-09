package br.edu.unifalmg.readingtracker.web.error;

/** One invalid field and the reason, e.g. { "field": "yearRead", "message": "..." }. */
public record FieldMessage(String field, String message) {
}
