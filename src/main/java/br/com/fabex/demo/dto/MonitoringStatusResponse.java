package br.com.fabex.demo.dto;

import java.time.Instant;

public record MonitoringStatusResponse(
        Instant timestamp,
        int customersInMemory,
        int totalGenerated,
        int lastProcessedId,
        int pendingCustomers,
        long freeMemoryKb,
        long usedMemoryKb,
        long totalMemoryKb,
        long maxMemoryKb
) {
}
