package com.example.centralinventory.infrastructure.adapter.out.message;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class InventoryProducerAdapter implements InventoryProducerPort {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.adjust}")
    private String topic;

    @Override
    public CompletableFuture<SendResult<String, Object>> publisher(EventDTO dto) {
        System.out.println("Enviando pedido para o Kafka no tópico: " + this.topic);
        return kafkaTemplate.send(this.topic, dto.sku().toString(), dto);
    }

}
