package com.example.centralinventory.infrastructure.adapter.in.web;

import com.example.centralinventory.application.dto.OperationResponse;
import com.example.centralinventory.application.usecase.InventoryUseCase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
class InventoryValidationMvcTest {

    private static final String URL = "/api/inventory/adjust";

    @Autowired
    private MockMvc mvc;

    @MockBean
    private InventoryUseCase useCase;

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {}                                                            | sku       | SKU is required.
            {"sku":"1","operation":"create"}                              | quantity  | Quantity is required.
            {"sku":"1","quantity":1}                                      | operation | Operation type is required.
            {"sku":"   ","quantity":1,"operation":"create"}              | sku       | SKU is required.
            {"sku":"1","quantity":-1,"operation":"create"}                | quantity  | Quantity must be non-negative.
            {"sku":"1","quantity":-0.5,"operation":"create"}              | quantity  | Invalid value.
            {"sku":"1","quantity":{},"operation":"create"}                | quantity  | Invalid value.
            {"sku":"1","quantity":1,"operation":"unknown"}                | operation | Invalid value.
            {"sku":"1","quantity":1,"operation":0}                        | operation | Invalid value.
            """)
    void shouldRejectInvalidFields(String payload, String field, String message) throws Exception {
        mvc.perform(post(URL).contentType(APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Request errors"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.errors[?(@.fieldName == '%s')].message".formatted(field)).value(message));
        verifyNoInteractions(useCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{\"sku\":", "{\"sku\":\"1\",\"quantity\":1,\"operation\":\"create\"} {}"})
    void shouldRejectUnreadableBody(String payload) throws Exception {
        mvc.perform(post(URL).contentType(APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid request body"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.errors").isEmpty());
        verifyNoInteractions(useCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "increment", "decrement"})
    void shouldKeepAcceptingZero(String operation) throws Exception {
        when(useCase.publisher(any())).thenReturn(CompletableFuture.completedFuture(new OperationResponse(true)));
        var result = mvc.perform(post(URL).contentType(APPLICATION_JSON)
                        .content("""
                                {"sku":"1","quantity":0,"operation":"%s"}
                                """.formatted(operation)))
                .andExpect(request().asyncStarted())
                .andReturn();
        mvc.perform(asyncDispatch(result)).andExpect(status().isAccepted());
    }
}
