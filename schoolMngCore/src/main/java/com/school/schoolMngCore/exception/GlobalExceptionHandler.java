package com.school.schoolMngCore.exception;

import com.school.schoolMngCore.controller.ApiComResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;


import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ─────────────────────────────────────────────
    //  400 – VALIDATION & BAD REQUEST
    // ─────────────────────────────────────────────


    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiComResponse<Void>> handleConflictException(ConflictException m) {
        // TODO: in real app → log full stack trace
        // logger.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiComResponse.error(m.getMessage()));
    }

    @ExceptionHandler(TokenExpiredException.class)
    public ResponseEntity<ApiComResponse<Void>> handleTokenExpired(TokenExpiredException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiComResponse.error("Token expired - please login again", null));
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiComResponse<Map<String, String>>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        err -> err.getDefaultMessage() != null ? err.getDefaultMessage() : "Invalid value",
                        (v1, v2) -> v1
                ));

        return ResponseEntity.badRequest().body(
                ApiComResponse.error("Validation failed", errors)
        );
    }


    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiComResponse<Map<String, String>>> handleConstraintViolation(
            ConstraintViolationException ex) {

        Map<String, String> errors = ex.getConstraintViolations().stream()
                .collect(Collectors.toMap(
                        v -> v.getPropertyPath().toString(),
                        ConstraintViolation::getMessage,
                        (msg1, msg2) -> msg1 + "; " + msg2
                ));

        return ResponseEntity.badRequest().body(
                ApiComResponse.error("Constraint violation", errors)
        );
    }

    @ExceptionHandler({BadRequestException.class, IllegalArgumentException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiComResponse<Void>> handleBadRequest(Exception ex) {
        return ResponseEntity.badRequest()
                .body(ApiComResponse.error(ex.getMessage() != null ? ex.getMessage() : "Invalid request"));
    }

    // ─────────────────────────────────────────────
    //  404 – NOT FOUND
    // ─────────────────────────────────────────────
    @ExceptionHandler({EntityNotFoundException.class, ResourceNotFoundException.class})
    public ResponseEntity<ApiComResponse<Void>> handleNotFound(Exception ex) {
        String msg = "Resource not found" +
                (ex.getMessage() != null ? ": " + ex.getMessage() : "");

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiComResponse.error(msg));
    }
    // ─────────────────────────────────────────────
    //  401 / 403 – SECURITY
    // ─────────────────────────────────────────────

    @ExceptionHandler({AuthenticationException.class, UnauthorizedException.class})
    public ResponseEntity<ApiComResponse<Void>> handleAuthentication(Exception ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiComResponse.error(ex.getMessage() != null ? ex.getMessage() : "Authentication failed"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiComResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiComResponse.error("Access denied – insufficient permissions"));
    }

    // ─────────────────────────────────────────────
    //  DATABASE CONSTRAINT VIOLATIONS
    // ─────────────────────────────────────────────

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiComResponse<Void>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        String message = "Database integrity violation";
        HttpStatus status = HttpStatus.CONFLICT;

        Throwable root = getRootCause(ex);
        String rootMsg = root.getMessage() != null ? root.getMessage().toLowerCase() : "";

        if (rootMsg.contains("duplicate") ||
                rootMsg.contains("unique") ||
                rootMsg.contains("violates unique constraint") ||
                root instanceof ConstraintViolationException) {

            message = extractDuplicateMessage(rootMsg);
        } else if (rootMsg.contains("foreign key")) {
            message = "Invalid reference – related record does not exist";
            status = HttpStatus.BAD_REQUEST;
        } else if (rootMsg.contains("not-null") || rootMsg.contains("cannot be null")) {
            message = "Required field missing or null value not allowed";
            status = HttpStatus.BAD_REQUEST;
        } else {
            message = "Data violates database rules";
            status = HttpStatus.BAD_REQUEST;
        }

        return ResponseEntity.status(status)
                .body(ApiComResponse.error(message));
    }

    private String extractDuplicateMessage(String msg) {
        if (msg.contains("duplicate entry") || msg.contains("duplicate key")) {
            return "Duplicate value – this record already exists";
        }
        if (msg.contains("violates unique constraint")) {
            try {
                // PostgreSQL / many DBs quote constraint name
                String constraint = msg.split("\"")[1];
                return "Duplicate entry – violates unique constraint: " + constraint;
            } catch (Exception e) {
                return "Duplicate entry – value already exists";
            }
        }
        return "Duplicate or conflicting value detected";
    }

    private Throwable getRootCause(Throwable ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    // ─────────────────────────────────────────────
    //  500 – CATCH-ALL (MUST BE LAST!)
    // ─────────────────────────────────────────────



    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiComResponse<Void>> handleAllExceptions(Exception ex) {
        // TODO: in real app → log full stack trace
        // logger.error("Unhandled exception", ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiComResponse.error("An unexpected error occurred. Please contact support."+ ex.getMessage()));
    }
}