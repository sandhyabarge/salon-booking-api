package com.app.salon.common;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    ResponseEntity<ProblemDetail> badRequest(BadRequestException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage(), req);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(NotFoundException ex, HttpServletRequest req) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage(), req);
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ProblemDetail> conflict(ConflictException ex, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), req);
    }

    @ExceptionHandler(ForbiddenException.class)
    ResponseEntity<ProblemDetail> forbidden(ForbiddenException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN, ex.getMessage(), req);
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ProblemDetail> credentials(BadCredentialsException ex, HttpServletRequest req) {
        return problem(HttpStatus.UNAUTHORIZED, "Invalid email or password", req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> integrity(
            DataIntegrityViolationException ex, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT, "The request conflicts with existing data", req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validation(
            MethodArgumentNotValidException ex, HttpServletRequest req) {
        ProblemDetail p = base(HttpStatus.BAD_REQUEST, "Request validation failed", req);
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        p.setProperty("errors", fields);
        return ResponseEntity.badRequest().body(p);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ProblemDetail> parameterValidation(
            HandlerMethodValidationException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "Request parameter validation failed", req);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    ResponseEntity<ProblemDetail> invalidSort(
            PropertyReferenceException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, validSortMessage(req.getRequestURI()), req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ProblemDetail> invalidParameter(
            MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST, "Invalid value for query parameter: " + ex.getName(), req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> malformed(
            HttpMessageNotReadableException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "Malformed JSON or an unsupported field value", req);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception ex, HttpServletRequest req) {
        log.error("Unhandled exception for {} {}", req.getMethod(), req.getRequestURI(), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", req);
    }

    private ResponseEntity<ProblemDetail> problem(
            HttpStatus status, String detail, HttpServletRequest req) {
        return ResponseEntity.status(status).body(withDetail(base(status, detail, req), detail));
    }

    private ProblemDetail withDetail(ProblemDetail p, String detail) {
        p.setDetail(detail);
        return p;
    }

    private ProblemDetail base(HttpStatus status, String detail, HttpServletRequest req) {
        ProblemDetail p = ProblemDetail.forStatus(status);
        p.setTitle(status.getReasonPhrase());
        p.setDetail(detail);
        p.setInstance(URI.create(req.getRequestURI()));
        p.setProperty("timestamp", Instant.now());
        return p;
    }

    private String validSortMessage(String path) {
        if (path.startsWith("/api/services"))
            return "Invalid service sort field. Use name, price, durationMinutes, createdAt, active, or id";
        if (path.startsWith("/api/slots"))
            return "Invalid slot sort field. Use startAt, endAt, or id";
        if (path.startsWith("/api/appointments"))
            return "Invalid appointment sort field. Use startAt, createdAt, status, price, or id";
        if (path.startsWith("/api/notifications"))
            return "Invalid notification sort field. Use createdAt, scheduledFor, sentAt, status, type, or id";
        return "Invalid sort field";
    }
}
