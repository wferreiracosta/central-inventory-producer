package com.example.centralinventory.application.service;

import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.port.out.InventoryProducerPort;
import com.example.centralinventory.application.port.out.PublicationException;
import com.example.centralinventory.application.port.out.PublicationException.Reason;
import com.example.centralinventory.domain.model.OperationEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    private static final OperationRequest REQUEST = new OperationRequest("1", 1L, OperationEnum.INCREMENT);

    @Mock
    private InventoryProducerPort port;

    @InjectMocks
    private InventoryService service;

    @Test
    void shouldWaitForPublicationConfirmation() {
        var confirmation = new CompletableFuture<Void>();
        when(port.publisher(new EventDTO(REQUEST))).thenReturn(confirmation);

        var response = service.publisher(REQUEST);
        assertThat(response).isNotDone();

        confirmation.complete(null);
        assertThat(response.join().sent()).isTrue();
    }

    @Test
    void shouldPropagatePublicationFailure() {
        var cause = new IllegalStateException("internal detail");
        var failure = new PublicationException(Reason.INTERNAL, cause);
        when(port.publisher(new EventDTO(REQUEST))).thenReturn(CompletableFuture.failedFuture(failure));

        assertThatThrownBy(() -> service.publisher(REQUEST).join())
                .isInstanceOf(CompletionException.class)
                .hasCause(failure)
                .hasRootCause(cause);
    }
}
