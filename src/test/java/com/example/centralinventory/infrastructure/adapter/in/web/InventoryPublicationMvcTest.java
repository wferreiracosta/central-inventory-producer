package com.example.centralinventory.infrastructure.adapter.in.web;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.service.InventoryService;
import com.example.centralinventory.domain.model.OperationEnum;
import com.example.centralinventory.infrastructure.adapter.out.message.InventoryProducerAdapter;
import jakarta.servlet.AsyncEvent;
import org.apache.kafka.common.errors.NetworkException;
import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.mock.web.MockAsyncContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
@Import({InventoryService.class, InventoryProducerAdapter.class})
class InventoryPublicationMvcTest {

    private static final String TOPIC = "central-inventory-adjust";
    private static final EventDTO EVENT = new EventDTO(" 123 ", 2L, OperationEnum.INCREMENT);
    private static final String PAYLOAD = """
            {"sku":" 123 ","quantity":2,"operation":"increment"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void shouldReturnAcceptedOnlyAfterKafkaAcknowledges() throws Exception {
        var confirmation = new CompletableFuture<SendResult<String, Object>>();
        when(kafkaTemplate.send(TOPIC, EVENT.sku(), EVENT)).thenReturn(confirmation);

        var result = publish();
        assertThat(result.getRequest().isAsyncStarted()).isTrue();
        assertThrows(IllegalStateException.class, () -> result.getAsyncResult(0));
        confirmation.complete(null);

        mvc.perform(asyncDispatch(result))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.sent").value(true))
                .andExpect(jsonPath("$.timestamp").exists());
        verify(kafkaTemplate).send(TOPIC, EVENT.sku(), EVENT);
    }

    @Test
    void shouldReturnUnavailableWhenSendThrowsBeforeReturningFuture() throws Exception {
        when(kafkaTemplate.send(TOPIC, EVENT.sku(), EVENT))
                .thenThrow(new KafkaException("internal wrapper", new NetworkException("internal broker")));
        assertFailure(publish(), 503, "Publication temporarily unavailable.");
    }

    @Test
    void shouldReturnGatewayTimeoutWhenKafkaDeliveryTimesOut() throws Exception {
        var confirmation = new CompletableFuture<SendResult<String, Object>>();
        when(kafkaTemplate.send(TOPIC, EVENT.sku(), EVENT)).thenReturn(confirmation);

        var result = publish();
        confirmation.completeExceptionally(new TimeoutException("internal broker"));
        assertFailure(result, 504, "Publication timed out.");
    }

    @Test
    void shouldReturnInternalErrorForUnexpectedPublicationFailure() throws Exception {
        when(kafkaTemplate.send(TOPIC, EVENT.sku(), EVENT))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("internal detail")));
        assertFailure(publish(), 500, "Publication failed.");
    }

    @Test
    void shouldReturnGatewayTimeoutWhenMvcWaitExpires() throws Exception {
        var confirmation = new CompletableFuture<SendResult<String, Object>>();
        when(kafkaTemplate.send(TOPIC, EVENT.sku(), EVENT)).thenReturn(confirmation);

        var result = publish();
        var context = (MockAsyncContext) result.getRequest().getAsyncContext();
        for (var listener : context.getListeners()) {
            listener.onTimeout(new AsyncEvent(context));
        }

        assertFailure(result, 504, "Publication timed out.");
        assertThat(confirmation.complete(null)).isTrue();
    }

    private MvcResult publish() throws Exception {
        return mvc.perform(post("/api/inventory/adjust").contentType(APPLICATION_JSON).content(PAYLOAD))
                .andExpect(request().asyncStarted())
                .andReturn();
    }

    private void assertFailure(MvcResult result, int code, String message) throws Exception {
        mvc.perform(asyncDispatch(result))
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.sent").value(false))
                .andExpect(jsonPath("$.errorMessage").value(message))
                .andExpect(jsonPath("$.timestamp").exists());
        verify(kafkaTemplate).send(TOPIC, EVENT.sku(), EVENT);
    }
}
