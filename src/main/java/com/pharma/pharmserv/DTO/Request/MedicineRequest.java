package com.pharma.pharmserv.DTO.Request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record MedicineRequest(
        @NotBlank(message = "Medicine name is required") @Size(max = 255, message = "Medicine name can have up to 255 characters") String name,

        @NotBlank(message = "Company name is required") @Size(max = 255, message = "Company name can have up to 255 characters") String companyName,

        @NotNull(message = "Low stock limit is required") @PositiveOrZero(message = "Low stock limit cannot be negative") @Max(value = 1_000_000, message = "Low stock limit cannot be more than 1000000") Integer lowStockLimit) {
}