package com.example.centralinventory.integration;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.domain.model.OperationEnum;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.List;

import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestPropertySource(locations = {"classpath:application-test.properties"})
@EmbeddedKafka(partitions = 1, topics = {"central-inventory-adjust"})
class InventoryControllerIntegrationTest {

    private final String URL = "/api/inventory/adjust";

    private static final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.kafka.topic.adjust}")
    private String topic;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest
    @CsvSource(value = {
            "null,1,INCREMENT,sku,SKU is required.",
    }, nullValues = "null")
    @DisplayName("Testing whether the return is an error if the sku value is invalid")
    void testingReturIsErrorSKUIsInvalid(String sku, Long quantity, OperationEnum operation, String field, String message) throws Exception {
        final var payload = new OperationRequest(sku, quantity, operation);

        final var request = MockMvcRequestBuilders
                .post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload));

        this.mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(BAD_REQUEST.value()))
                .andExpect(jsonPath("$.message").value("Request errors"))
                .andExpect(jsonPath("$.errors[0].fieldName").value(field))
                .andExpect(jsonPath("$.errors[0].message").value(message));
    }

    @ParameterizedTest
    @CsvSource(value = {
            "null,null,INCREMENT,sku,quantity,SKU is required.,Quantity is required.",
            "null,1,null,sku,operation,SKU is required.,Operation type is required.",
            "1,null,null,quantity,operation,Quantity is required.,Operation type is required."
    }, nullValues = "null")
    @DisplayName("Testing multiple error returns")
    void testingMulitpleErrorReturns(
            String skuValue, Long quantityValue, OperationEnum operationValue, String firstField,
            String secondField, String firstMessage, String secondMessage
    ) throws Exception {
        final var payload = new OperationRequest(skuValue, quantityValue, operationValue);

        final var request = MockMvcRequestBuilders
                .post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload));

        this.mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(BAD_REQUEST.value()))
                .andExpect(jsonPath("$.message").value("Request errors"))
                .andExpect(jsonPath("$.errors[*].fieldName", hasItems(firstField, secondField)))
                .andExpect(jsonPath("$.errors[*].message", hasItems(firstMessage, secondMessage)));
    }

    @Test
    @DisplayName("Testing whether the return will be an error if the quantity is null")
    void testingRequestWithQuantityNull() throws Exception {
        final var payload = new OperationRequest("1", null, OperationEnum.INCREMENT);

        final var request = MockMvcRequestBuilders
                .post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload));

        this.mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(BAD_REQUEST.value()))
                .andExpect(jsonPath("$.message").value("Request errors"))
                .andExpect(jsonPath("$.errors[0].fieldName").value("quantity"))
                .andExpect(jsonPath("$.errors[0].message").value("Quantity is required."));

    }

    @Test
    @DisplayName("Testing whether the return will be an error if the operation is null")
    void testingRequestWithOperationNull() throws Exception {
        final var payload = new OperationRequest("1", 1L, null);

        final var request = MockMvcRequestBuilders
                .post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload));

        this.mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(BAD_REQUEST.value()))
                .andExpect(jsonPath("$.message").value("Request errors"))
                .andExpect(jsonPath("$.errors[0].fieldName").value("operation"))
                .andExpect(jsonPath("$.errors[0].message").value("Operation type is required."));

    }

    @ParameterizedTest
    @CsvSource(value = {
            "1,1,INCREMENT,true",
            "1,1,CREATE,true",
            "1,1,DECREMENT,true"
    }, nullValues = "null")
    @DisplayName("Testing success return on message publishing")
    void testingSuccessReturnOnMessagePublishing(String skuValue, Long quantityValue, OperationEnum operationValue, boolean sent) throws Exception {
        final var payload = new OperationRequest(skuValue, quantityValue, operationValue);

        final var request = MockMvcRequestBuilders
                .post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload));

        final var mvcResult = mvc.perform(request)
                .andExpect(request().asyncStarted())
                .andReturn();

        this.mvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.sent").value(sent));

        final var consumerProps = KafkaTestUtils.consumerProps(
                "testGroup", "true", embeddedKafka
        );
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        try (var consumer = new KafkaConsumer<String, String>(consumerProps)) {
            consumer.subscribe(List.of(topic));
            var record = KafkaTestUtils.getSingleRecord(consumer, topic);
            var expectedMessage = mapper.writeValueAsString(new EventDTO(payload));
            assertEquals(expectedMessage, record.value());
        }
    }

}
