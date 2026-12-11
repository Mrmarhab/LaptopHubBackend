package com.laptophub.laptophub_backend.exception;
import com.laptophub.laptophub_backend.exception.RateLimitExceededException;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.MDC;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.ExceptionHandler;
import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ErrorResponse;
import com.laptophub.laptophub_backend.dto.FieldErrorResponse;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.nio.file.AccessDeniedException;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldErrorResponse(e.getField(), e.getDefaultMessage())).toList();
        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED.name(), "Request validation failed", request, errors);
    }
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex, HttpServletRequest request) {
        if (ex.isForReturnValue()) {
            log.error("Controller return validation failed. Trace ID: {}", MDC.get(ApiConstants.TRACE_ID_KEY));
            return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR.name(), "An unexpected server error occurred", request, null);
        }
        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED.name(), "Request parameter validation failed", request, null);
    }
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.CONSTRAINT_VIOLATION.name(), "Request constraints were violated", request, null);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidJson(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST_BODY.name(), "Request body is missing or contains invalid data", request, null);
    }
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.MISSING_PARAMETER.name(), "A required request parameter is missing", request, List.of(new FieldErrorResponse(ex.getParameterName(), "Required parameter is missing")));
    }
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER_TYPE.name(), "Request parameter has an invalid type", request, List.of(new FieldErrorResponse(ex.getName(), "Invalid parameter type")));
    }
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.NOT_FOUND, ErrorCode.ENDPOINT_NOT_FOUND.name(), "Requested endpoint was not found", request, null);
    }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED.name(), "HTTP method is not supported for this endpoint", request, null, ex.getHeaders());
    }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.UNSUPPORTED_MEDIA_TYPE.name(), "Request content type is not supported", request, null, ex.getHeaders());
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, ErrorCode.DATA_INTEGRITY_VIOLATION.name(), "The operation conflicts with existing data", request, null);
    }
    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ErrorResponse> handleOptimisticLocking(Exception ex, HttpServletRequest request) {
        log.warn("Concurrent modification. Trace ID: {}", MDC.get(ApiConstants.TRACE_ID_KEY));
        return buildResponse(HttpStatus.CONFLICT, ErrorCode.CONCURRENT_MODIFICATION.name(), "The resource was modified by another operation. Refresh the data and try again.", request, null);
    }
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse> handleBaseException(BaseException ex, HttpServletRequest request) {
        return buildResponse(ex.getStatus(), ex.getCode(), ex.getMessage(), request, null);
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(

            AccessDeniedException exception,

            HttpServletRequest request

    ) {

        ErrorResponse response = ErrorResponse.of(

                HttpStatus.FORBIDDEN.value(),

                ErrorCode.ACCESS_DENIED.name(),

                "You do not have permission to access this resource",

                request.getRequestURI(),

                MDC.get(ApiConstants.TRACE_ID_KEY)
        );

        return ResponseEntity

                .status(HttpStatus.FORBIDDEN)

                .header("Cache-Control", "no-store")

                .body(response);
    }
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRateLimitExceeded(

            RateLimitExceededException exception,

            HttpServletRequest request

    ) {

        ErrorResponse response = ErrorResponse.of(

                HttpStatus.TOO_MANY_REQUESTS.value(),

                exception.getCode(),

                exception.getMessage(),

                request.getRequestURI(),

                MDC.get("traceId")
        );

        return ResponseEntity

                .status(HttpStatus.TOO_MANY_REQUESTS)

                .header(
                        "Retry-After",
                        Long.toString(
                                exception.getRetryAfterSeconds()
                        )
                )

                .header(
                        "Cache-Control",
                        "no-store"
                )

                .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception ex, HttpServletRequest request) {
        // Preserve other framework HTTP statuses, e.g. 406.
        if (ex instanceof org.springframework.web.ErrorResponse frameworkError) {
            HttpStatusCode status = frameworkError.getStatusCode();
            if (status.is5xxServerError()) log.error("Framework failure. Trace ID: {}", MDC.get(ApiConstants.TRACE_ID_KEY), ex);
            return buildResponse(status, "HTTP_" + status.value(), status.is5xxServerError()
                    ? "An unexpected server error occurred" : "The request could not be processed", request, null, frameworkError.getHeaders());
        }
        log.error("Unexpected exception. Trace ID: {}", MDC.get(ApiConstants.TRACE_ID_KEY), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR.name(), "An unexpected server error occurred", request, null);
    }
    private ResponseEntity<ErrorResponse> buildResponse(HttpStatusCode status, String code,
                                                        String message, HttpServletRequest request, List<FieldErrorResponse> errors) {
        return buildResponse(status, code, message, request, errors, HttpHeaders.EMPTY);
    }
    private ResponseEntity<ErrorResponse> buildResponse(HttpStatusCode status, String code,
                                                        String message, HttpServletRequest request, List<FieldErrorResponse> errors, HttpHeaders headers) {
        return ResponseEntity.status(status).headers(headers).body(ErrorResponse.of(status.value(), code,
                message, request.getRequestURI(), MDC.get(ApiConstants.TRACE_ID_KEY), errors));
    }
}
