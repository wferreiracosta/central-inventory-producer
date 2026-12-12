package com.example.centralinventory.infrastructure.adapter.out.message;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import com.example.centralinventory.application.port.out.PublicationException;
import com.example.centralinventory.application.port.out.PublicationException.Reason;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.errors.RetriableException;
import org.apache.kafka.common.errors.TimeoutException;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class InventoryProducerAdapter implements InventoryProducerPort {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final PublicationMetrics metrics = new PublicationMetrics();

    @Value("${app.kafka.topic.adjust}")
    private String topic;

    @Override
    public CompletableFuture<Void> publisher(EventDTO dto) {
        String correlationId = MDC.get("correlationId");
        long start = System.nanoTime();
        CompletableFuture<SendResult<String, Object>> send;
        try {
            send = kafkaTemplate.send(topic, dto.sku(), dto);
        } catch (RuntimeException failure) {
            send = CompletableFuture.failedFuture(failure);
        }
        return send.handle((result, failure) -> {
            long duration = System.nanoTime() - start;
            var error = failure == null ? null : classify(failure);
            metrics.record(duration, error, correlationId);
            if (error != null) {
                throw error;
            }
            return null;
        });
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
