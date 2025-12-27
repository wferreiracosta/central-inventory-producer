package com.example.centralinventory.application.dto;

import com.example.centralinventory.domain.model.OperationEnum;

public record EventDTO(
        String sku,
        Long quantity,
        OperationEnum operation
) {
    public EventDTO(OperationRequest request) {
        this(request.sku(), request.quantity(), request.operation());
    }
}
