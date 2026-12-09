package br.edu.unifalmg.readingtracker.web.error;

import java.util.List;

/** Body of every error response (400, 404, 409): { status, message, errors }. */
public record ApiError(int status, String message, List<FieldMessage> errors) {
}
