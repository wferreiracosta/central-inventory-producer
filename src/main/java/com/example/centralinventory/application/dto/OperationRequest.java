package com.example.centralinventory.application.dto;

import com.example.centralinventory.domain.model.OperationEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OperationRequest(

        @Schema(description = "Non-blank SKU identifier", example = "1", minLength = 1)
        @NotBlank(message = "SKU is required.")
        String sku,

        @Schema(description = "Non-negative product quantity", example = "1", minimum = "0")
        @NotNull(message = "Quantity is required.")
        @Min(value = 0, message = "Quantity must be non-negative.")
        Long quantity,

        @Schema(description = "Type of operation, increment, decrement or create", example = "increment")
        @NotNull(message = "Operation type is required.")
        OperationEnum operation
) {
}
