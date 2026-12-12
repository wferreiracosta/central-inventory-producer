package com.example.centralinventory.application.port.out;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.domain.model.OperationEnum;
import com.example.centralinventory.infrastructure.adapter.out.message.InventoryProducerAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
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

    @Test
    void shouldMeasureEachSendOnceIncludingSynchronousFailures(CapturedOutput output) {
        var event = new EventDTO("123", 2L, OperationEnum.INCREMENT);
        var pending = new CompletableFuture<SendResult<String, Object>>();
        when(kafkaTemplate.send(TOPIC, event.sku(), event))
                .thenReturn(pending)
                .thenThrow(new IllegalStateException("send failed"))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("delivery failed")));

        adapter.publisher(event);
        assertThat(output.getAll()).doesNotContain("inventory.publication");
        pending.complete(null);
        adapter.publisher(event);
        adapter.publisher(event);

        var measurements = output.getAll().lines()
                .filter(line -> line.contains("inventory.publication"))
                .toList();
        assertThat(measurements).hasSize(3);
        assertThat(measurements.get(0)).containsPattern("SUCCESS count=1 durationNs=([1-9][0-9]*) totalDurationNs=\\1$");
        assertThat(measurements.get(1)).containsPattern("INTERNAL count=1 durationNs=([1-9][0-9]*) totalDurationNs=\\1$");
        assertThat(measurements.get(2)).containsPattern("INTERNAL count=2 durationNs=[1-9][0-9]* totalDurationNs=[1-9][0-9]*");
        assertThat(output.getAll()).contains("IllegalStateException: send failed");
    }
}
