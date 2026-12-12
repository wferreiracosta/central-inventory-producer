package com.example.centralinventory.infrastructure.adapter.in.web;

import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.dto.OperationResponse;
import com.example.centralinventory.application.usecase.InventoryUseCase;
import com.example.centralinventory.infrastructure.adapter.in.web.response.ValidationError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/inventory/adjust")
public class InventoryController {

    private final InventoryUseCase inventoryUseCase;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(
            summary = "Publish an inventory adjustment",
            description = "Publish an inventory adjustment. HTTP 202 confirms Kafka acknowledged the event."
    )
    @ApiResponse(responseCode = "202", description = "Publication acknowledged by Kafka", content = {
            @Content(schema = @Schema(implementation = OperationResponse.class), examples = @ExampleObject(value = """
                    {"sent":true,"errorMessage":null,"timestamp":"2026-01-01T12:00:00.000+00:00"}
                    """),
                    mediaType = "application/json")
    })
    @ApiResponse(responseCode = "400", description = "Invalid request", content =
            @Content(schema = @Schema(implementation = ValidationError.class), examples = @ExampleObject(value = """
                    {"status":400,"message":"Request errors","timestamp":"2026-01-01T12:00:00.000+00:00","errors":[{"fieldName":"sku","message":"SKU is required."}]}
                    """),
                    mediaType = "application/json"))
    @ApiResponse(responseCode = "503", description = "Publication temporarily unavailable", content =
            @Content(schema = @Schema(implementation = OperationResponse.class), examples = @ExampleObject(value = """
                    {"sent":false,"errorMessage":"Publication temporarily unavailable.","timestamp":"2026-01-01T12:00:00.000+00:00"}
                    """),
                    mediaType = "application/json"))
    @ApiResponse(responseCode = "504", description = "Kafka or HTTP deadline expired. Delivery may still succeed.", content =
            @Content(schema = @Schema(implementation = OperationResponse.class), examples = @ExampleObject(value = """
                    {"sent":false,"errorMessage":"Publication timed out.","timestamp":"2026-01-01T12:00:00.000+00:00"}
                    """),
                    mediaType = "application/json"))
    @ApiResponse(responseCode = "500", description = "Unexpected publication failure", content =
            @Content(schema = @Schema(implementation = OperationResponse.class), examples = @ExampleObject(value = """
                    {"sent":false,"errorMessage":"Publication failed.","timestamp":"2026-01-01T12:00:00.000+00:00"}
                    """),
                    mediaType = "application/json"))
    public CompletableFuture<OperationResponse> publisher(@Valid @RequestBody OperationRequest request) {
        return inventoryUseCase.publisher(request);
    }

}
