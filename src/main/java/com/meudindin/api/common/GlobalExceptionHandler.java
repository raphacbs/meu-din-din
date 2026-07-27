package com.meudindin.api.common;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> handleNotFound() {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", "Resource not found"
        );
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, Object> handleInvalidCredentials() {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", "Invalid credentials"
        );
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> handleEmailAlreadyRegistered() {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", "Email already registered"
        );
    }

    @ExceptionHandler(AccessDeniedBusinessException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, Object> handleForbidden() {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", "Forbidden"
        );
    }

    @ExceptionHandler({ValidationException.class, MethodArgumentNotValidException.class, IllegalArgumentException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(Exception ex) {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", ex.getMessage()
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleMaxUploadSize() {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "message", "Uploaded file exceeds the maximum allowed size"
        );
    }
}
