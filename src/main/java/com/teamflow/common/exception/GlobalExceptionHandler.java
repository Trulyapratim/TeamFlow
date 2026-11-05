package com.teamflow.common.exception;

import com.teamflow.common.response.ApiErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice // Makes exception-handling methods available across Controllers
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex) {

        Map<String, List<String>> fieldErrors = new HashMap<>();

        for (FieldError error : ex.getBindingResult().getFieldErrors()) {

            String fieldName = error.getField();
            String errorMessage = error.getDefaultMessage();

            fieldErrors.putIfAbsent(fieldName, new ArrayList<>());

            fieldErrors.get(fieldName).add(errorMessage);
        }

        ApiErrorResponse response = new ApiErrorResponse(
                400,
                "Validation Failed",
                "Please correct the invalid fields",
                fieldErrors
        );

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedJson(HttpMessageNotReadableException ex) {

        ApiErrorResponse response = new ApiErrorResponse(
                400,
                "Malformed JSON",
                "Please provide a valid JSON request body",
                java.util.Collections.emptyMap()
        );

        return ResponseEntity.badRequest().body(response);
    }
}