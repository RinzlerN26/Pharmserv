package com.pharma.pharmserv.DTO.Request;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record BatchRequest(
        @NotBlank(message = "Batch number is required") @Size(max = 50, message = "Batch number can have up to 50 characters") String batchNumber,

        @NotBlank(message = "Dealer name is required") @Size(max = 255, message = "Dealer name can have up to 255 characters") String dealerName,

        @NotNull(message = "Purchase rate is required") @Positive(message = "Purchase rate must be greater than 0") @Digits(integer = 8, fraction = 2, message = "Purchase rate can have up to 8 digits and 2 decimal places") BigDecimal purchaseRate,

        @NotNull(message = "Expiry date is required") LocalDate expiryDate) {
}