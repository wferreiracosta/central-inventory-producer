package com.example.centralinventory.application.service;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import com.example.centralinventory.domain.model.OperationEnum;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.ActiveProfiles;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
class InventoryServiceTest {

    @Mock
    private InventoryProducerPort port;

    private InventoryService service;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new InventoryService(port);
    }

    @ParameterizedTest
    @CsvSource({
            "1,1,INCREMENT,true",
            "2,5,DECREMENT,true"
    })
    @DisplayName("Testing send message with success")
    void testingSendMessageWithSuccess(String productId, Long quantity, OperationEnum operation, boolean expected) {
        var request = new OperationRequest(productId, quantity, operation);

        var record = new ProducerRecord<String, Object>("topic-test", "key", "value");
        var metadata = new RecordMetadata(null, 0, 0, 0, 0L, 0, 0);
        var sendResult = new SendResult<>(record, metadata);

        when(port.publisher(any(EventDTO.class)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        var future = service.publisher(request);
        var response = future.join(); // Espera o resultado da future

        assertThat(response.sent()).isEqualTo(expected);
    }


    @ParameterizedTest
    @CsvSource({
            "1,1,INCREMENT,false",
            "2,5,DECREMENT,false"
    })
    @DisplayName("Testing send message with error")
    void testingSendMessageWithError(String productId, Long quantity, OperationEnum operation, boolean expected) {
        var request = new OperationRequest(productId, quantity, operation);

        when(port.publisher(any(EventDTO.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka error")));

        var future = service.publisher(request);
        var response = future.join(); // Espera o resultado da future

        assertThat(response.sent()).isEqualTo(expected);
    }

}
