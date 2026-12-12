package com.example.centralinventory.infrastructure.adapter.out.message;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import com.example.centralinventory.application.port.out.PublicationException;
import com.example.centralinventory.application.port.out.PublicationException.Reason;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.errors.RetriableException;
import org.apache.kafka.common.errors.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class InventoryProducerAdapter implements InventoryProducerPort {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.adjust}")
    private String topic;

    @Override
    public CompletableFuture<Void> publisher(EventDTO dto) {
        try {
            return kafkaTemplate.send(topic, dto.sku(), dto).handle((result, failure) -> {
                if (failure != null) {
                    throw classify(failure);
                }
                return null;
            });
        } catch (RuntimeException failure) {
            return CompletableFuture.failedFuture(classify(failure));
        }
    }

    private PublicationException classify(Throwable failure) {
        for (var cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof TimeoutException) {
                return new PublicationException(Reason.TIMEOUT, failure);
            }
            if (cause instanceof RetriableException) {
                return new PublicationException(Reason.UNAVAILABLE, failure);
            }
        }
        return new PublicationException(Reason.INTERNAL, failure);
    }

}
