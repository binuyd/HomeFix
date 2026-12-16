package lk.homefix.common.web;

import jakarta.servlet.http.HttpServletRequest;
import lk.homefix.common.dto.ApiError;
import lk.homefix.common.exception.ConflictException;
import lk.homefix.common.exception.ForbiddenException;
import lk.homefix.common.exception.NotFoundException;
import lk.homefix.common.exception.UnauthorizedException;
import lk.homefix.common.exception.ValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

/**
 * Maps domain and validation failures to the one API error shape used across modules.
 *
 * <p>Keeping HTTP mapping in one advice prevents feature controllers from leaking
 * framework exceptions or inconsistent JSON structures.</p>
 */
@RestControllerAdvice
public class RestExceptionHandler {

    /**
     * Maps a missing resource to HTTP 404.
     *
     * @param exception missing-resource exception
     * @param request failed HTTP request
     * @return consistent API error response
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException exception, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", exception.getMessage(), request, List.of());
    }

    /**
     * Maps a state conflict or invalid transition to HTTP 409.
     *
     * @param exception conflict exception
     * @param request failed HTTP request
     * @return consistent API error response
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> handleConflict(ConflictException exception, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "CONFLICT", exception.getMessage(), request, List.of());
    }

    /**
     * Maps authorization failures to HTTP 403.
     *
     * @param exception forbidden exception
     * @param request failed HTTP request
     * @return consistent API error response
     */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException exception, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "FORBIDDEN", exception.getMessage(), request, List.of());
    }

    /**
     * Maps invalid authentication credentials to HTTP 401 without revealing account state.
     *
     * @param exception authentication exception
     * @param request failed HTTP request
     * @return consistent API error response
     */
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(
            UnauthorizedException exception,
            HttpServletRequest request
    ) {
        return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", exception.getMessage(), request, List.of());
    }

    /**
     * Maps service-level validation failures to HTTP 400.
     *
     * @param exception validation exception
     * @param request failed HTTP request
     * @return consistent API error response
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiError> handleValidation(ValidationException exception, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", exception.getMessage(), request, List.of());
    }

    /**
     * Converts Bean Validation field failures into stable field-detail strings.
     *
     * @param exception validation binding exception
     * @param request failed HTTP request
     * @return consistent API error response
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        List<String> details = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Validation failed", request, details);
    }

    private ResponseEntity<ApiError> build(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            List<String> details
    ) {
        ApiError body = new ApiError(
                Instant.now(),
                status.value(),
                status.name(),
                code,
                message,
                request.getRequestURI(),
                details
        );
        return ResponseEntity.status(status).body(body);
    }
}
