package com.pharma.pharmserv.DTO.Response;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MedicineResponse(
        Integer id,
        String name,
        String companyName,
        Integer lowStockLimit,
        Long totalStock,
        Long sellableStock,
        LocalDate nearestExpiry) {

    @JsonProperty
    public boolean lowStock() {
        return sellableStock <= lowStockLimit;
    }
}