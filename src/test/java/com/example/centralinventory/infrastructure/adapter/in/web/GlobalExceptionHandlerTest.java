package com.example.centralinventory.infrastructure.adapter.in.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("Testing return of MethodArgumentNotValidException")
    void testingReturnMethodArgumentNotValidException() {
        final var productId = new FieldError("operationRequest", "productId", "Product ID must be a valid id.");
        final var quantity = new FieldError("operationRequest", "quantity", "Product ID must be a valid id.");
        final var operation = new FieldError("operationRequest", "operation", "Product ID must be a valid id.");
        final var expectedErrors = List.of(productId, quantity, operation);
        
        final var bindingResult = mock(BindingResult.class);
        when(bindingResult.getFieldErrors()).thenReturn(expectedErrors);

        final var ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        final var result = handler.methodArgumentNotValid(ex);

        assertEquals(result.getStatusCode(), BAD_REQUEST);
        verify(ex, times(1)).getBindingResult();

        final var erros = result.getBody().errors();
        for (int i = 0; i < expectedErrors.size(); i++) {
            assertEquals(expectedErrors.get(i).getField(), erros.get(i).fieldName());
            assertEquals(expectedErrors.get(i).getDefaultMessage(), erros.get(i).message());
        }
    }

}
