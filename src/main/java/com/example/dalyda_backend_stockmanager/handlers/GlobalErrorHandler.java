package com.example.dalyda_backend_stockmanager.handlers;

import com.example.dalyda_backend_stockmanager.exceptions.BusinessException;
import com.example.dalyda_backend_stockmanager.exceptions.InsufficientStockException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@ControllerAdvice
public class GlobalErrorHandler extends ResponseEntityExceptionHandler {

    // ─── 400 Validation (Bean Validation on @RequestBody) ────────────────────
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        List<String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.toList());

        Map<String, Object> errors = new LinkedHashMap<>();
        errors.put("validation_errors", fieldErrors);

        var response = new GenericResponse<>("Validation failed. Please check the submitted fields.", errors);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // ─── 400 Validation (Bean Validation on @RequestParam / @PathVariable) ───
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<GenericResponse<?>> handleConstraintViolation(ConstraintViolationException ex) {
        List<String> violations = ex.getConstraintViolations()
                .stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.toList());
        var response = new GenericResponse<>("Request parameter validation failed.", violations);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // ─── 400 Malformed JSON / Unreadable body ─────────────────────────────────
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        String message = "Malformed or unreadable request body.";
        String cause = ex.getMessage();
        if (cause != null && cause.contains("not one of the values accepted for Enum class")) {
            message = "Invalid enum value provided. " + extractEnumHint(cause);
        } else if (cause != null && cause.contains("Cannot deserialize value of type")) {
            message = "Invalid value type in request body. " + extractTypeHint(cause);
        }
        var response = new GenericResponse<>(message, null);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // ─── 400 Missing required @RequestParam ───────────────────────────────────
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        String message = "Required parameter '" + ex.getParameterName() + "' is missing.";
        var response = new GenericResponse<>(message, null);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // ─── 400 Wrong type for path variable / request param ─────────────────────
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<GenericResponse<?>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String expected = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";
        String message = "Invalid value '" + ex.getValue() + "' for parameter '" + ex.getName() +
                "'. Expected type: " + expected + ".";
        var response = new GenericResponse<>(message, null);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // ─── 400 General bad argument ─────────────────────────────────────────────
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<GenericResponse<?>> handleIllegalArgument(IllegalArgumentException ex) {
        var response = new GenericResponse<>(ex.getMessage(), null);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // ─── 401 Bad credentials (wrong password) ─────────────────────────────────
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<GenericResponse<?>> handleBadCredentials(BadCredentialsException ex) {
        var response = new GenericResponse<>("Invalid email or password. Please try again.", null);
        return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
    }

    // ─── 401 Disabled account ─────────────────────────────────────────────────
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<GenericResponse<?>> handleDisabled(DisabledException ex) {
        var response = new GenericResponse<>("Your account is disabled. Please contact the administrator.", null);
        return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
    }

    // ─── 401 Locked account ───────────────────────────────────────────────────
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<GenericResponse<?>> handleLocked(LockedException ex) {
        var response = new GenericResponse<>("Your account is locked. Please contact the administrator.", null);
        return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
    }

    // ─── 403 Access denied ────────────────────────────────────────────────────
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<GenericResponse<?>> handleAccessDenied(AccessDeniedException ex) {
        var response = new GenericResponse<>("Access denied. You do not have permission to perform this action.", null);
        return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
    }

    // ─── 404 Resource not found ───────────────────────────────────────────────
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<GenericResponse<?>> handleResourceNotFound(ResourceNotFoundException ex) {
        var response = new GenericResponse<>(ex.getMessage(), null);
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    // ─── 409 Duplicate key / email already in use ─────────────────────────────
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<GenericResponse<?>> handleDuplicateKey(DuplicateKeyException ex) {
        var response = new GenericResponse<>(ex.getMessage(), null);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    // ─── 409 Insufficient stock ───────────────────────────────────────────────
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<GenericResponse<?>> handleInsufficientStock(InsufficientStockException ex) {
        var response = new GenericResponse<>(ex.getMessage(), null);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    // ─── 409 Business rule violation ──────────────────────────────────────────
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<GenericResponse<?>> handleBusinessException(BusinessException ex) {
        var response = new GenericResponse<>(ex.getMessage(), null);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    // ─── 409 DB constraint violation (unique, FK, etc.) ───────────────────────
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<GenericResponse<?>> handleDataIntegrity(DataIntegrityViolationException ex) {
        String message = "Data integrity violation. A record with this data already exists or a required reference is missing.";
        String cause = ex.getMostSpecificCause().getMessage();
        if (cause != null && cause.contains("duplicate key")) {
            message = "A record with the same unique identifier already exists.";
        }
        var response = new GenericResponse<>(message, null);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    // ─── 409 Multiple records found for unique lookup ─────────────────────────
    @ExceptionHandler(IncorrectResultSizeDataAccessException.class)
    public ResponseEntity<GenericResponse<?>> handleIncorrectResultSize(IncorrectResultSizeDataAccessException ex) {
        var response = new GenericResponse<>("Multiple records found for this lookup. Please ensure codes are unique.", null);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    // ─── 409 Business logic illegal state ─────────────────────────────────────
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<GenericResponse<?>> handleIllegalState(IllegalStateException ex) {
        var response = new GenericResponse<>(ex.getMessage(), null);
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    // ─── 500 Known runtime failures (e.g. file generation) ──────────────────
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<GenericResponse<?>> handleRuntimeException(RuntimeException ex) {
        log.error("Runtime exception: {}", ex.getMessage(), ex);
        String message = ex.getMessage() != null
                ? ex.getMessage()
                : "An unexpected runtime error occurred.";
        var response = new GenericResponse<>(message, null);
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ─── 500 Catch-all ────────────────────────────────────────────────────────
    @ExceptionHandler(Exception.class)
    public ResponseEntity<GenericResponse<?>> handleAll(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        var response = new GenericResponse<>(
                "An unexpected error occurred. Please contact support if the problem persists.", null);
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────
    private String extractEnumHint(String cause) {
        int idx = cause.indexOf("Enum class: `");
        if (idx >= 0) {
            String sub = cause.substring(idx);
            int end = sub.indexOf('`', 13);
            if (end > 0) {
                String enumClass = sub.substring(13, end);
                int valIdx = sub.indexOf("values accepted for Enum class");
                if (valIdx >= 0) {
                    int bracket = sub.indexOf('[', valIdx);
                    int closeBracket = sub.indexOf(']', bracket);
                    if (bracket >= 0 && closeBracket > bracket) {
                        return "Accepted values for " + enumClass + ": " + sub.substring(bracket, closeBracket + 1);
                    }
                }
                return "Unknown enum type: " + enumClass;
            }
        }
        return "";
    }

    private String extractTypeHint(String cause) {
        if (cause.contains("UUID")) return "The provided ID is not a valid UUID format.";
        if (cause.contains("LocalDate")) return "Date must be in ISO format: YYYY-MM-DD.";
        if (cause.contains("LocalDateTime")) return "DateTime must be in ISO format: YYYY-MM-DDTHH:mm:ss.";
        if (cause.contains("Integer") || cause.contains("Long")) return "Expected a numeric integer value.";
        if (cause.contains("BigDecimal") || cause.contains("Double")) return "Expected a numeric decimal value.";
        return "";
    }
}
