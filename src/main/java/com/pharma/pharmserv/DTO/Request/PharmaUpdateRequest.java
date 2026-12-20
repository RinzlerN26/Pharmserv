package com.pharma.pharmserv.DTO.Request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record PharmaUpdateRequest(
        @Pattern(regexp = NOT_BLANK, message = "Medicine name cannot be blank") String medicineName,
        @Pattern(regexp = NOT_BLANK, message = "Company name cannot be blank") String companyName,
        @Pattern(regexp = NOT_BLANK, message = "Dealer name cannot be blank") String dealerName,
        @Positive(message = "Purchase rate must be greater than 0") @Digits(integer = 8, fraction = 2, message = "Purchase rate can have up to 8 digits and 2 decimal places") BigDecimal purchaseRate,
        @JsonFormat(lenient = OptBoolean.FALSE) LocalDate expiryDate) {

    private static final String NOT_BLANK = "(?s).*\\S.*";
}