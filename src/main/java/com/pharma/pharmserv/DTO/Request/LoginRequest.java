package com.pharma.pharmserv.DTO.Request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "User ID is required") String userStringId,
        @NotBlank(message = "Password is required") String userPass) {
}