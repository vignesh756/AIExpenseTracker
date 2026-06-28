package com.expensetracker.auth.exception;

import com.expensetracker.auth.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex,
                                                      HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.debug("Validation error at {}: {}", request.getRequestURI(), message);
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, request.getRequestURI());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiError> handleEmailExists(EmailAlreadyExistsException ex,
                                                       HttpServletRequest request) {
        log.warn("Email conflict at {}: {}", request.getRequestURI(), ex.getMessage());
        return error(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException ex,
                                                              HttpServletRequest request) {
        log.warn("Invalid credentials at {}", request.getRequestURI());
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiError> handleInvalidToken(InvalidTokenException ex,
                                                        HttpServletRequest request) {
        log.warn("Invalid token at {}: {}", request.getRequestURI(), ex.getMessage());
        return error(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<ApiError> handleInvalidCurrentPassword(InvalidCurrentPasswordException ex,
                                                                  HttpServletRequest request) {
        log.warn("Invalid current password at {}", request.getRequestURI());
        return error(HttpStatus.UNAUTHORIZED, "INVALID_CURRENT_PASSWORD", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(SamePasswordException.class)
    public ResponseEntity<ApiError> handleSamePassword(SamePasswordException ex,
                                                        HttpServletRequest request) {
        log.warn("Same password rejected at {}", request.getRequestURI());
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "SAME_PASSWORD", ex.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred", request.getRequestURI());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code,
                                            String message, String path) {
        return ResponseEntity.status(status)
                .body(new ApiError(Instant.now(), status.value(), code, message, path));
    }
}
