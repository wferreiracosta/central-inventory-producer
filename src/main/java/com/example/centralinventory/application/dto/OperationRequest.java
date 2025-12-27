package com.example.centralinventory.application.dto;

import com.example.centralinventory.domain.model.OperationEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OperationRequest(

        @Schema(description = "SKU identifier", example = "1")
        @NotNull(message = "SKU is required.")
        String sku,

        @Schema(description = "Product quantity", example = "1")
        @NotNull(message = "Quantity is required.")
        Long quantity,

        @Schema(description = "Type of operation, increment, decrement or create", example = "increment")
        @NotNull(message = "Operation type is required.")
        OperationEnum operation
) {
}

