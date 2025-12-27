package com.example.centralinventory.application.port.out;

import com.example.centralinventory.application.dto.EventDTO;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

public interface InventoryProducerPort {

    CompletableFuture<SendResult<String, Object>> publisher(EventDTO dto);

}
