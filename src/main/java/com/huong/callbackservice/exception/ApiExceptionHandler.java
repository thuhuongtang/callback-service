package com.huong.callbackservice.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
        // body validation
    ResponseEntity<ApiError> body(MethodArgumentNotValidException ex) {
        var issues = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> new ApiError.FieldIssue(f.getField(), f.getDefaultMessage())).toList();
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_FAILED",
                "Invalid request", issues));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> badType(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(new ApiError("INVALID_ID",
                "Payment id must be a valid UUID", List.of()));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> params(HandlerMethodValidationException ex) {
        var issues = ex.getParameterValidationResults().stream()
                .flatMap(r -> {
                    if (r instanceof ParameterErrors pe) {            // @Valid object, e.g. the request body
                        return pe.getFieldErrors().stream()
                                .map(f -> new ApiError.FieldIssue(f.getField(), f.getDefaultMessage()));
                    }
                    return r.getResolvableErrors().stream()           // @RequestHeader, @PathVariable, ...
                            .map(e -> new ApiError.FieldIssue(
                                    r.getMethodParameter().getParameterName(), e.getDefaultMessage()));
                })
                .sorted(Comparator.comparing(ApiError.FieldIssue::field))
                .toList();
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_FAILED", "Invalid request", issues));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<ApiError> missingHeader(MissingRequestHeaderException ex) {
        return ResponseEntity.badRequest().body(new ApiError(
                "MISSING_HEADER", "Missing header: " + ex.getHeaderName(), List.of()
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
        // bad JSON, unknown enum value
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(new ApiError("MALFORMED_REQUEST",
                "Request body is not valid JSON or has an unsupported value", List.of()));
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    ResponseEntity<ApiError> conflict(IdempotencyConflictException ex) {
        return ResponseEntity.unprocessableContent().body(
                new ApiError("IDEMPOTENCY_KEY_REUSED", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    ResponseEntity<ApiError> paymentNotFound(PaymentNotFoundException ex) {
        return ResponseEntity.status(404).body(
                new ApiError("PAYMENT_NOT_FOUND", ex.getMessage(), List.of())
        );
    }

    @ExceptionHandler(InvalidCallbackHeaderException.class)
    ResponseEntity<ApiError> invalidSignature(InvalidCallbackHeaderException ex) {
        return ResponseEntity.status(401).body(
                new ApiError("INVALID_CALLBACK_HEADER", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(InvalidCallbackPayloadException.class)
    ResponseEntity<ApiError> invalidCallbackPayload(InvalidCallbackPayloadException ex) {
        return ResponseEntity.badRequest().body(
                new ApiError("INVALID_CALLBACK_PAYLOAD", ex.getMessage(), List.of()));
    }
}
