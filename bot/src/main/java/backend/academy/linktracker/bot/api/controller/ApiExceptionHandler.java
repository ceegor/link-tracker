package backend.academy.linktracker.bot.api.controller;

import backend.academy.linktracker.bot.api.dto.ApiErrorResponse;
import backend.academy.linktracker.bot.api.error.ApiErrorResponseFactory;
import jakarta.validation.ConstraintViolationException;
import java.net.BindException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final ApiErrorResponseFactory factory;

    public ApiExceptionHandler(ApiErrorResponseFactory factory) {
        this.factory = factory;
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiErrorResponse> handleValidation(Exception ex) {
        return badRequest("Validation failed", ex);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class})
    public ResponseEntity<ApiErrorResponse> handleBadJson(HttpMessageNotReadableException ex) {
        return badRequest("Malformed JSON request", ex);
    }

    private ResponseEntity<ApiErrorResponse> badRequest(String description, Exception ex) {
        ApiErrorResponse body = factory.build(HttpStatus.BAD_REQUEST, description, ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
