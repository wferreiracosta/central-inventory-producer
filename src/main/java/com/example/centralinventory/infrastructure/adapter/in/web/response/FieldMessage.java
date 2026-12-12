package com.example.centralinventory.infrastructure.adapter.in.web.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

public record FieldMessage(

        @Schema(description = "Field with error", example = "sku")
        String fieldName,

        @Schema(description = "Error message", example = "SKU is required.")
        String message

) implements Serializable {
}
