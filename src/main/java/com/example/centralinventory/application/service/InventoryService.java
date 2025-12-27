package com.example.centralinventory.application.service;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.dto.OperationResponse;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import com.example.centralinventory.application.usecase.InventoryUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService implements InventoryUseCase {

    private final InventoryProducerPort port;

    @Override
    public CompletableFuture<OperationResponse> publisher(OperationRequest request) {
        final var event = new EventDTO(request);
        return port.publisher(event)
                .handle((result, ex) -> {
                    if (ex != null) {
                        log.error("Message sent with error", ex);
                        return new OperationResponse(false, ex.getLocalizedMessage());
                    }
                    log.info("Message sent with success: {}", result.getProducerRecord().value());
                    return new OperationResponse(true);
                });
    }

}
