package com.example.centralinventory.application.service;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.dto.OperationResponse;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import com.example.centralinventory.application.usecase.InventoryUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class InventoryService implements InventoryUseCase {

    private final InventoryProducerPort port;

    @Override
    public CompletableFuture<OperationResponse> publisher(OperationRequest request) {
        final var event = new EventDTO(request);
        return port.publisher(event).thenApply(ignored -> new OperationResponse(true));
    }

}
