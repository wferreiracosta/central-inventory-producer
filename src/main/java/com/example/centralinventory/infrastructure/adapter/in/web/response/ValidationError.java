package com.example.centralinventory.infrastructure.adapter.in.web.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.sql.Timestamp;
import java.util.List;

public record ValidationError(

        @Schema(description = "Error status", example = "404")
        Integer status,

        @Schema(description = "Error message", example = "Department not found")
        String message,

        @Schema(description = "Error timestamp", example = "2021-03-24 16:48:05.591")
        Timestamp timestamp,

        @Schema(description = "Errors list")
        List<FieldMessage> errors

) {
}
