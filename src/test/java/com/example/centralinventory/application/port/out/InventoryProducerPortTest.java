package com.example.centralinventory.application.port.out;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.domain.model.OperationEnum;
import com.example.centralinventory.infrastructure.adapter.out.message.InventoryProducerAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.TestPropertySource;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@TestPropertySource(locations = {"classpath:application-test.properties"})
class InventoryProducerPortTest {

    private InventoryProducerPort adapter;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.adjust}")
    private String topic;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        adapter = new InventoryProducerAdapter(kafkaTemplate);
    }

    @ParameterizedTest
    @CsvSource({
            "1,1,INCREMENT",
            "2,5,DECREMENT"
    })
    @DisplayName("Should publish event to Kafka and return future")
    void shouldPublishEvent(String sku, Long quantity, OperationEnum operation) throws Exception {
        final var dto = new EventDTO(new OperationRequest(sku, quantity, operation)); // Preencha conforme necessário

        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();

        when(kafkaTemplate.send(topic, dto.sku().toString(), dto)).thenReturn(future);

        final var result = adapter.publisher(dto);

        verify(kafkaTemplate, times(1)).send(topic, dto.sku().toString(), dto);
        assertEquals(future, result);
    }

}
