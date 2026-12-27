package com.parkinggarage.web;

import com.parkinggarage.service.exception.AlreadyParkedException;
import com.parkinggarage.service.exception.SessionNotFoundException;
import com.parkinggarage.service.exception.SpotNotFoundException;
import com.parkinggarage.service.exception.SpotOccupiedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.stream.Collectors;

/**
 * Renders every error as {@code {"error","message"}}.
 *
 * <p>Extends {@link ResponseEntityExceptionHandler} so that the errors Spring handles itself
 * (malformed JSON, wrong HTTP method, unknown path) follow the contract too. Otherwise they
 * come back in Spring's default shape, which has no {@code message} field at all and renders
 * as an empty error in the frontend.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(SpotOccupiedException.class)
    public ResponseEntity<ApiError> handleSpotOccupied(SpotOccupiedException ex) {
        return error(HttpStatus.CONFLICT, "SPOT_OCCUPIED", ex.getMessage());
    }

    @ExceptionHandler(AlreadyParkedException.class)
    public ResponseEntity<ApiError> handleAlreadyParked(AlreadyParkedException ex) {
        return error(HttpStatus.CONFLICT, "ALREADY_PARKED", ex.getMessage());
    }

    @ExceptionHandler(SpotNotFoundException.class)
    public ResponseEntity<ApiError> handleSpotNotFound(SpotNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "SPOT_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<ApiError> handleSessionNotFound(SessionNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", ex.getMessage());
    }

    /** Thrown by the login endpoint; everywhere else the entry point answers first. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleBadCredentials(AuthenticationException ex) {
        return error(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Virheellinen käyttäjätunnus tai salasana");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Unhandled exception while processing a request", ex);
        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "Request could not be processed due to an unexpected error");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return handleExceptionInternal(ex, new ApiError("VALIDATION_ERROR", message), headers, status, request);
    }

    /** Single funnel for the superclass's handlers: swap in our body, keep its status code. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Object responseBody = body instanceof ApiError ? body : toApiError(status);
        return super.handleExceptionInternal(ex, responseBody, headers, status, request);
    }

    private static ApiError toApiError(HttpStatusCode status) {
        return new ApiError(codeOf(status), messageOf(status));
    }

    /** Spelled out rather than taken from Spring, so the contract does not shift with its wording. */
    private static String messageOf(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Request body could not be read";
            case 404 -> "Resource not found";
            case 405 -> "HTTP method not supported for this path";
            case 415 -> "Request content type not supported";
            default -> "Request could not be processed";
        };
    }

    private static String codeOf(HttpStatusCode status) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        return resolved != null ? resolved.name() : "ERROR";
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(code, message));
    }
}
