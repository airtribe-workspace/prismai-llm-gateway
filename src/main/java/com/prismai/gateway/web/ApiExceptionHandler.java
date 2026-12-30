package com.prismai.gateway.web;

import com.prismai.gateway.exception.PrismException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(PrismException.class)
    ResponseEntity<Object> gatewayError(PrismException ex) {
        return respond(ex.status(), HttpHeaders.EMPTY, ex.getMessage(), ex.code());
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    ResponseEntity<Object> dependencyUnavailable(Exception ex) {
        log.error("Data store unavailable", ex);
        return respond(HttpStatus.SERVICE_UNAVAILABLE, HttpHeaders.EMPTY,
                "The gateway is temporarily unavailable", "service_unavailable");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, HttpHeaders.EMPTY, "Internal gateway error", "internal_error");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        String message = body instanceof ProblemDetail problem && problem.getDetail() != null
                ? problem.getDetail() : "Request could not be processed";
        String type = status.value() == HttpStatus.NOT_FOUND.value() ? "not_found_error" : "invalid_request_error";
        return respond(status, headers, message, type);
    }

    private ResponseEntity<Object> respond(HttpStatusCode status, HttpHeaders headers, String message, String type) {
        return ResponseEntity.status(status).headers(headers).body(ApiError.of(message, type));
    }
}
