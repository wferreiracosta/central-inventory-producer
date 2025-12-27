package com.example.centralinventory.application.usecase;

import com.example.centralinventory.application.dto.OperationRequest;
import com.example.centralinventory.application.dto.OperationResponse;

import java.util.concurrent.CompletableFuture;

public interface InventoryUseCase {

    CompletableFuture<OperationResponse> publisher(OperationRequest request);

}
