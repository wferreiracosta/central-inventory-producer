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
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryProducerPortTest {

    private static final String TOPIC = "central-inventory-adjust";

    private InventoryProducerPort adapter;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        adapter = new InventoryProducerAdapter(kafkaTemplate);
        ReflectionTestUtils.setField(adapter, "topic", TOPIC);
    }

    @ParameterizedTest
    @CsvSource({
            "1,1,INCREMENT",
            "2,5,DECREMENT"
    })
    @DisplayName("Should publish event to Kafka and return future")
    void shouldPublishEvent(String sku, Long quantity, OperationEnum operation) {
        final var dto = new EventDTO(new OperationRequest(sku, quantity, operation));

        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();

        when(kafkaTemplate.send(TOPIC, dto.sku(), dto)).thenReturn(future);

        final var result = adapter.publisher(dto);

        verify(kafkaTemplate).send(TOPIC, dto.sku(), dto);
        assertThat(result).isNotDone();
        future.complete(null);
        assertThat(result).isCompletedWithValue(null);
    }

}
