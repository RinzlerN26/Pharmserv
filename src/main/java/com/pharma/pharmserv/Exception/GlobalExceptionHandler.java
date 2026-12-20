package com.pharma.pharmserv.Exception;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.pharma.pharmserv.DTO.Response.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(CustomServiceException.class)
    public ResponseEntity<Object> handleCustomException(CustomServiceException ex) {
        return build(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthentication() {
        return build(HttpStatus.UNAUTHORIZED, "Please sign in to continue.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied() {
        return build(HttpStatus.FORBIDDEN, "You do not have permission to do this.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex) {
        logger.warn("Database rejected the data", ex);

        if (ex.getCause() instanceof ConstraintViolationException) {
            return build(HttpStatus.CONFLICT, "This conflicts with an existing record.");
        }
        return build(HttpStatus.BAD_REQUEST, "One or more values are not valid.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGenericException(Exception ex) {
        logger.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again later.");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            @NonNull Exception ex,
            @Nullable Object body,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode status,
            @NonNull WebRequest request) {

        if (status.is5xxServerError()) {
            return handleGenericException(ex);
        }
        return build(status, describe(ex));
    }

    private String describe(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException invalidBody) {
            return join(invalidBody.getAllErrors());
        }
        if (ex instanceof HandlerMethodValidationException invalidParameter) {
            return join(invalidParameter.getAllErrors());
        }
        if (ex instanceof HttpMessageNotReadableException) {
            if (ex.getCause() instanceof JsonMappingException cause && !cause.getPath().isEmpty()) {
                return "Invalid value for " + cause.getPath().getLast().getFieldName();
            }
            return "Request body is missing or not valid JSON.";
        }
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            return springError.getBody().getDetail();
        }
        return "Invalid request.";
    }

    private String join(List<? extends MessageSourceResolvable> errors) {
        return errors.stream()
                .map(error -> error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(", "));
    }

    private ResponseEntity<Object> build(HttpStatusCode status, String message) {
        return ResponseEntity.status(status.value())
                .body(new ErrorResponse(LocalDateTime.now(), status.value(), message));
    }
}