package com.prismai.gateway.api;

import com.prismai.gateway.service.PrismException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(PrismException.class)
    ResponseEntity<ApiError> prism(PrismException e){return ResponseEntity.status(e.status()).body(ApiError.of(e.getMessage(),e.code()));}
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e){return ResponseEntity.badRequest().body(ApiError.of("Request validation failed: messages and model are required","invalid_request_error"));}
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> generic(Exception e){return ResponseEntity.status(500).body(ApiError.of("Internal gateway error","internal_error"));}
}
