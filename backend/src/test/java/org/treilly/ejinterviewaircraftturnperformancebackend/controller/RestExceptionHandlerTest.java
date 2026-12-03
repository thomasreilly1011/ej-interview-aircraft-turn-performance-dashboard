package org.treilly.ejinterviewaircraftturnperformancebackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.AirportNotFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.ApiErrorResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class RestExceptionHandlerTest {

    private static final String PATH = "/api/airports/performance";

    private final RestExceptionHandler handler = new RestExceptionHandler();

    @Mock
    private HttpServletRequest request;

    @BeforeEach
    void stubRequest() {
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn(PATH);
    }

    @Test
    @DisplayName("handleInvalidRequest returns 400 listing missing and unparseable query parameters")
    void handlesInvalidRequest() {
        final MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getFieldErrors()).thenReturn(List.of(
                new FieldError("request", "from", "2026-13-01", true, null, null, "conversion failed"),
                new FieldError("request", "to", null, false, null, null, "must not be null")));

        final ResponseEntity<ApiErrorResponse> response = handler.handleInvalidRequest(exception, request);

        assertError(response, HttpStatus.BAD_REQUEST,
                "'from' has invalid value '2026-13-01', expected format YYYY-MM-DD; 'to' must not be null");
        verify(exception).getFieldErrors();
        verifyRequestRead();
        verifyNoMoreInteractions(exception, request);
    }

    @Test
    @DisplayName("handleInvalidDateRange returns 400 with the range violation message")
    void handlesInvalidDateRange() {
        final ResponseEntity<ApiErrorResponse> response = handler.handleInvalidDateRange(
                new InvalidDateRangeException(LocalDate.parse("2026-08-09"), LocalDate.parse("2026-08-03")), request);

        assertError(response, HttpStatus.BAD_REQUEST, "'from' (2026-08-09) must not be after 'to' (2026-08-03)");
        verifyRequestRead();
        verifyNoMoreInteractions(request);
    }

    @Test
    @DisplayName("handleAirportNotFound returns 404 naming the unknown airport")
    void handlesAirportNotFound() {
        final ResponseEntity<ApiErrorResponse> response = handler.handleAirportNotFound(new AirportNotFoundException("XXX"), request);

        assertError(response, HttpStatus.NOT_FOUND, "No airport with an SLA definition exists for code 'XXX'");
        verifyRequestRead();
        verifyNoMoreInteractions(request);
    }

    @Test
    @DisplayName("handleNoResource returns 404 for unmapped paths")
    void handlesNoResource() {
        final NoResourceFoundException exception = mock(NoResourceFoundException.class);
        when(exception.getBody()).thenReturn(ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No static resource api/x."));

        final ResponseEntity<ApiErrorResponse> response = handler.handleNoResource(exception, request);

        assertError(response, HttpStatus.NOT_FOUND, "No static resource api/x.");
        verify(exception).getBody();
        verifyRequestRead();
        verifyNoMoreInteractions(exception, request);
    }

    @Test
    @DisplayName("handleMethodNotSupported returns 405 for unsupported HTTP methods")
    void handlesMethodNotSupported() {
        final HttpRequestMethodNotSupportedException exception = mock(HttpRequestMethodNotSupportedException.class);
        when(exception.getBody()).thenReturn(ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED, "Method 'POST' is not supported."));

        final ResponseEntity<ApiErrorResponse> response = handler.handleMethodNotSupported(exception, request);

        assertError(response, HttpStatus.METHOD_NOT_ALLOWED, "Method 'POST' is not supported.");
        verify(exception).getBody();
        verifyRequestRead();
        verifyNoMoreInteractions(exception, request);
    }

    @Test
    @DisplayName("handleUnexpected returns 500 with a generic message that hides internal details")
    void handlesUnexpected() {
        final ResponseEntity<ApiErrorResponse> response = handler.handleUnexpected(new IllegalStateException("secret internals"), request);

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
        verify(request).getMethod();
        verify(request, times(2)).getRequestURI();
        verifyNoMoreInteractions(request);
    }

    private void assertError(final ResponseEntity<ApiErrorResponse> response, final HttpStatus status, final String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isEqualTo(ApiErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(PATH)
                .build());
    }

    private void verifyRequestRead() {
        verify(request).getMethod();
        verify(request, times(2)).getRequestURI();
    }
}
