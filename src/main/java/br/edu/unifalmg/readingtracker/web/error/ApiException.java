package br.edu.unifalmg.readingtracker.web.error;

import org.springframework.http.HttpStatus;

import java.util.List;

/** Thrown by the services; GlobalExceptionHandler turns it into an ApiError response. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final List<FieldMessage> errors;

    public ApiException(HttpStatus status, String message, List<FieldMessage> errors) {
        super(message);
        this.status = status;
        this.errors = List.copyOf(errors);
    }

    public static ApiException validation(List<FieldMessage> errors) {
        return new ApiException(HttpStatus.BAD_REQUEST, "Validation failed", errors);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message, List.of());
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message, List.of());
    }

    public HttpStatus getStatus() {
        return status;
    }

    public List<FieldMessage> getErrors() {
        return errors;
    }
}
