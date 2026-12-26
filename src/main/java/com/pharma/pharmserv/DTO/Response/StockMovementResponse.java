package com.pharma.pharmserv.DTO.Response;

import java.time.Instant;

import com.pharma.pharmserv.Enums.StockMovementType;

public record StockMovementResponse(
        Long id,
        String batchNumber,
        StockMovementType type,
        Integer quantityChange,
        Integer quantityAfter,
        String reason,
        Instant createdAt) {
}