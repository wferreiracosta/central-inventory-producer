package com.example.centralinventory.infrastructure.adapter.in.web;

import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.dto.OperationResponse;
import com.example.centralinventory.application.usecase.InventoryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/inventory/adjust")
public class InventoryController {

    private final InventoryUseCase inventoryUseCase;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(
            summary = "Adjust stock product",
            description = "Adjust stock product"
    )
    @ApiResponse(responseCode = "202", content = {
            @Content(schema = @Schema(implementation = OperationResponse.class), mediaType = "application/json")
    })
    public CompletableFuture<OperationResponse> publisher(@Valid @RequestBody OperationRequest request) {
        return inventoryUseCase.publisher(request);
    }

}
