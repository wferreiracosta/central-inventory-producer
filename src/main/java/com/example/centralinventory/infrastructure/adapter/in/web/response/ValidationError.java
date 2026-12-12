package com.example.centralinventory.infrastructure.adapter.in.web.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.sql.Timestamp;
import java.util.List;

public record ValidationError(

        @Schema(description = "HTTP error status", example = "400")
        Integer status,

        @Schema(description = "Error message", example = "Request errors")
        String message,

        @Schema(description = "Error timestamp", example = "2026-01-01T12:00:00.000+00:00")
        Timestamp timestamp,

        @Schema(description = "Errors list")
        List<FieldMessage> errors

) {
}
