package com.example.centralinventory.infrastructure.adapter.in.web;

import com.example.centralinventory.infrastructure.adapter.in.web.response.FieldMessage;
import com.example.centralinventory.infrastructure.adapter.in.web.response.ValidationError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.sql.Timestamp;
import java.util.List;

import static java.lang.System.currentTimeMillis;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationError> methodArgumentNotValid(final MethodArgumentNotValidException e) {
        final var error = map(BAD_REQUEST.value(), "Request errors", currentTimeMillis(), map(e));
        return ResponseEntity.status(BAD_REQUEST).body(error);
    }

    private List<FieldMessage> map(MethodArgumentNotValidException e) {
        return e.getBindingResult().getFieldErrors().stream()
                .map(x -> new FieldMessage(x.getField(), x.getDefaultMessage()))
                .toList();
    }

    private ValidationError map(final Integer value, final String message, final Long currentTimeMillis, final List<FieldMessage> erros) {
        return new ValidationError(value, message, new Timestamp(currentTimeMillis), erros);
    }

}
