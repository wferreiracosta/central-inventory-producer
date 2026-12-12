package com.example.centralinventory.application.port.out;

import com.example.centralinventory.application.dto.EventDTO;

import java.util.concurrent.CompletableFuture;

public interface InventoryProducerPort {

    CompletableFuture<Void> publisher(EventDTO dto);

}
