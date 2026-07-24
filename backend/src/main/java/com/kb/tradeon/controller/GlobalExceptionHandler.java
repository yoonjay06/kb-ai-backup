package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ErrorResponse;
import com.kb.tradeon.dto.ErrorResponse.FieldErrorResponse;
import com.kb.tradeon.service.AuthenticationRequiredException;
import com.kb.tradeon.service.DuplicateUsernameException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;
import java.util.Optional;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ErrorResponse handleValidation(MethodArgumentNotValidException e) {
        List<FieldErrorResponse> errors = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new FieldErrorResponse(
                        error.getField(),
                        Optional.ofNullable(error.getDefaultMessage()).orElse("올바르지 않은 값입니다.")
                ))
                .toList();

        return ErrorResponse.of("VALIDATION_ERROR", "요청 값이 올바르지 않습니다.", errors);
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ErrorResponse handleMethodValidation(HandlerMethodValidationException e) {
        return ErrorResponse.of("VALIDATION_ERROR", "요청 값이 올바르지 않습니다.", List.of());
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ErrorResponse handleNotReadable(HttpMessageNotReadableException e) {
        return ErrorResponse.of("INVALID_JSON", "요청 JSON 형식이 올바르지 않습니다.");
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(EntityNotFoundException.class)
    public ErrorResponse handleNotFound(EntityNotFoundException e) {
        return ErrorResponse.of("NOT_FOUND", e.getMessage());
    }

    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler(AuthenticationRequiredException.class)
    public ErrorResponse handleUnauthorized(AuthenticationRequiredException e) {
        return ErrorResponse.of("UNAUTHORIZED", e.getMessage());
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(DuplicateUsernameException.class)
    public ErrorResponse handleDuplicateUsername(DuplicateUsernameException e) {
        return ErrorResponse.of("DUPLICATE_USERNAME", e.getMessage());
    }
}
