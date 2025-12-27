package com.example.centralinventory.application.dto;

import java.sql.Timestamp;

import static java.lang.System.currentTimeMillis;

public record OperationResponse(
        boolean sent,
        String errorMessage,
        Timestamp timestamp
) {
    public OperationResponse(boolean sent, String errorMessage) {
        this(sent, errorMessage, new Timestamp(currentTimeMillis()));
    }

    public OperationResponse(boolean sent) {
        this(sent, null, new Timestamp(currentTimeMillis()));
    }
}
