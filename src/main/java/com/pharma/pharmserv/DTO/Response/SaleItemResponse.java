package com.pharma.pharmserv.DTO.Response;

import java.time.LocalDate;

import com.pharma.pharmserv.Entities.MedicineBatch;

public record SaleItemResponse(
        String batchNumber,
        LocalDate expiryDate,
        int quantity) {

    public static SaleItemResponse of(MedicineBatch batch, int quantity) {
        return new SaleItemResponse(batch.getBatchNumber(), batch.getExpiryDate(), quantity);
    }
}