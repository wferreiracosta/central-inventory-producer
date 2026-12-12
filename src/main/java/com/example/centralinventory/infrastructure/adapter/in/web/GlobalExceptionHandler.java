package com.example.centralinventory.infrastructure.adapter.in.web;

import com.example.centralinventory.application.dto.OperationResponse;
import com.example.centralinventory.application.port.out.PublicationException;
import com.example.centralinventory.infrastructure.adapter.in.web.response.FieldMessage;
import com.example.centralinventory.infrastructure.adapter.in.web.response.ValidationError;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;

import java.sql.Timestamp;
import java.util.List;
import java.util.Set;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.GATEWAY_TIMEOUT;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Set<String> REQUEST_FIELDS = Set.of("sku", "quantity", "operation");
    private static final String PUBLICATION_TIMEOUT = "Publication timed out.";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationError> methodArgumentNotValid(MethodArgumentNotValidException exception) {
        var errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldMessage(error.getField(), error.getDefaultMessage()))
                .toList();
        return badRequest("Request errors", errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ValidationError> unreadableRequest(HttpMessageNotReadableException exception) {
        if (exception.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
            var field = mismatch.getPath().get(0).getFieldName();
            if (field != null && REQUEST_FIELDS.contains(field)) {
                return badRequest("Request errors", List.of(new FieldMessage(field, "Invalid value.")));
            }
        }
        return badRequest("Invalid request body", List.of());
    }

    @ExceptionHandler(PublicationException.class)
    public ResponseEntity<OperationResponse> publicationFailed(PublicationException exception) {
        log.warn("Inventory publication failed ({})", exception.reason(), exception);
        return switch (exception.reason()) {
            case UNAVAILABLE -> publicationError(SERVICE_UNAVAILABLE, "Publication temporarily unavailable.");
            case TIMEOUT -> publicationError(GATEWAY_TIMEOUT, PUBLICATION_TIMEOUT);
            case INTERNAL -> publicationError(INTERNAL_SERVER_ERROR, "Publication failed.");
        };
    }

    @ExceptionHandler(AsyncRequestTimeoutException.class)
    public ResponseEntity<OperationResponse> publicationTimedOut(AsyncRequestTimeoutException exception) {
        log.warn("HTTP request timed out while waiting for inventory publication", exception);
        return publicationError(GATEWAY_TIMEOUT, PUBLICATION_TIMEOUT);
    }

    private ResponseEntity<OperationResponse> publicationError(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new OperationResponse(false, message));
    }

    private ResponseEntity<ValidationError> badRequest(String message, List<FieldMessage> errors) {
        return ResponseEntity.badRequest()
                .body(new ValidationError(BAD_REQUEST.value(), message, new Timestamp(System.currentTimeMillis()), errors));
    }
}
