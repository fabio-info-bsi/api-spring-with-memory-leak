package br.com.fabex.demo.dto;

public record BatchOperationResponse(
        String message,
        int requestedCount,
        int processedCount,
        int totalCustomersInMemory
) {
}
