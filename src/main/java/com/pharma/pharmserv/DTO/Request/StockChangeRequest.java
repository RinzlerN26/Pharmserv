package com.pharma.pharmserv.DTO.Request;

import com.pharma.pharmserv.Enums.StockMovementType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockChangeRequest(
        @NotNull(message = "Type is required") StockMovementType type,

        @NotNull(message = "Quantity is required") @Min(value = -1_000_000, message = "Quantity cannot be less than -1000000") @Max(value = 1_000_000, message = "Quantity cannot be more than 1000000") Integer quantityChange,

        @Size(max = 255, message = "Reason can have up to 255 characters") String reason) {
}