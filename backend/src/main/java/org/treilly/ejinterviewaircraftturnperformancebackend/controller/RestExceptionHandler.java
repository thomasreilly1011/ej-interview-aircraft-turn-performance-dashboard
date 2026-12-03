package org.treilly.ejinterviewaircraftturnperformancebackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.AirportNotFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.ApiErrorResponse;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.CLIENT_ERROR;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.SERVER_ERROR;

@Slf4j
@RestControllerAdvice
public class RestExceptionHandler {

    private static final String FIELD_ERROR_SEPARATOR = "; ";
    private static final String FIELD_MESSAGE = "'%s' %s";
    private static final String INVALID_VALUE_MESSAGE = "'%s' has invalid value '%s', expected format YYYY-MM-DD";
    private static final String UNEXPECTED_ERROR_MESSAGE = "An unexpected error occurred";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(final MethodArgumentNotValidException exception,
                                                                 final HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, describeFieldErrors(exception), request);
    }

    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidDateRange(final InvalidDateRangeException exception,
                                                                   final HttpServletRequest request) {
        return clientError(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(AirportNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleAirportNotFound(final AirportNotFoundException exception,
                                                                  final HttpServletRequest request) {
        return clientError(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoResource(final NoResourceFoundException exception,
                                                             final HttpServletRequest request) {
        return clientError(HttpStatus.NOT_FOUND, exception.getBody().getDetail(), request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(final HttpRequestMethodNotSupportedException exception,
                                                                     final HttpServletRequest request) {
        return clientError(HttpStatus.METHOD_NOT_ALLOWED, exception.getBody().getDetail(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(final Exception exception, final HttpServletRequest request) {
        log.error(SERVER_ERROR, request.getMethod(), request.getRequestURI(), HttpStatus.INTERNAL_SERVER_ERROR.value(), exception);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_ERROR_MESSAGE, request);
    }

    private ResponseEntity<ApiErrorResponse> clientError(final HttpStatus status, final String message,
                                                         final HttpServletRequest request) {
        log.warn(CLIENT_ERROR, request.getMethod(), request.getRequestURI(), status.value(), message);
        return respond(status, message, request);
    }

    private ResponseEntity<ApiErrorResponse> respond(final HttpStatus status, final String message,
                                                     final HttpServletRequest request) {
        return ResponseEntity.status(status).body(ApiErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .build());
    }

    private String describeFieldErrors(final MethodArgumentNotValidException exception) {
        return exception.getFieldErrors().stream()
                .map(this::describeFieldError)
                .collect(Collectors.joining(FIELD_ERROR_SEPARATOR));
    }

    private String describeFieldError(final FieldError fieldError) {
        return fieldError.isBindingFailure()
                ? INVALID_VALUE_MESSAGE.formatted(fieldError.getField(), fieldError.getRejectedValue())
                : FIELD_MESSAGE.formatted(fieldError.getField(), fieldError.getDefaultMessage());
    }
}
