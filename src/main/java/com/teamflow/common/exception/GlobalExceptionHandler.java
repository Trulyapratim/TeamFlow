package com.teamflow.common.exception;

import com.teamflow.allocation.exception.AllocationConflictException;
import com.teamflow.common.response.ApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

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

    @ExceptionHandler(com.teamflow.auth.AccountService.LoginConflict.class)
    ResponseEntity<ApiErrorResponse> loginConflict(com.teamflow.auth.AccountService.LoginConflict ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiErrorResponse(409, "Login conflict", ex.getMessage(), Map.of()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex) {

        ApiErrorResponse error = new ApiErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Conflict",
                integrityMessage(ex),
                Map.of()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    private String integrityMessage(DataIntegrityViolationException ex) {
        if (ex.getMostSpecificCause() instanceof java.sql.SQLException cause) {
            if ("23505".equals(cause.getSQLState())) {
                return "A unique value is already in use. Check the email or existing account.";
            }
            if ("23514".equals(cause.getSQLState())) {
                return "A database check failed. Ask the administrator to verify the database migrations.";
            }
        }
        return "The database could not save this change. Check the record and related data.";
    }

    @ExceptionHandler(AllocationConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleAllocationConflict(
            AllocationConflictException ex) {

        ApiErrorResponse error = new ApiErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Allocation Conflict",
                ex.getMessage(),
                Map.of()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }


    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            NoSuchElementException ex
    ) {
        ApiErrorResponse error = new ApiErrorResponse(
                404,
                "Not Found",
                ex.getMessage(),
                Map.of()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }


    @ExceptionHandler({IllegalArgumentException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiErrorResponse> invalidInput(){
        return ResponseEntity.badRequest().body(new ApiErrorResponse(400,"Bad Request","Invalid request parameters",Map.of()));
    }
}
