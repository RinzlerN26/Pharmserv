package com.pharma.pharmserv.DTO.Request;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SaleRequest(
        @NotNull(message = "Medicine is required") Integer medicineId,

        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be greater than 0") @Max(value = 1_000_000, message = "Quantity cannot be more than 1000000") Integer quantity,

        @NotNull(message = "Selling price is required") @Positive(message = "Selling price must be greater than 0") @Digits(integer = 8, fraction = 2, message = "Selling price can have up to 8 digits and 2 decimal places") BigDecimal unitPrice) {
}