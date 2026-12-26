package com.pharma.pharmserv.DTO.Request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddBatchRequest(
        @NotNull(message = "Batch details are required") @Valid BatchRequest batch,

        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be greater than 0") @Max(value = 1_000_000, message = "Quantity cannot be more than 1000000") Integer quantity) {
}