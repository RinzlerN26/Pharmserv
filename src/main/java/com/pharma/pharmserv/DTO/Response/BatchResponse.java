package com.pharma.pharmserv.DTO.Response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.pharma.pharmserv.Entities.MedicineBatch;

public record BatchResponse(
        Integer id,
        String batchNumber,
        String dealerName,
        BigDecimal purchaseRate,
        LocalDate expiryDate,
        Long daysToExpiry,
        int quantity) {

    public static BatchResponse from(MedicineBatch batch, LocalDate today) {
        LocalDate expiryDate = batch.getExpiryDate();
        return new BatchResponse(
                batch.getId(),
                batch.getBatchNumber(),
                batch.getDealerName(),
                batch.getPurchaseRate(),
                expiryDate,
                expiryDate == null ? null : ChronoUnit.DAYS.between(today, expiryDate),
                batch.getQuantity());
    }
}