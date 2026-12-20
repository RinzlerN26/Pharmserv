package com.pharma.pharmserv.DTO.Request;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class PharmaRequest {

    @NotBlank(message = "Medicine name is required")
    private String medicineName;

    @NotBlank(message = "Company name is required")
    private String companyName;

    @NotBlank(message = "Dealer name is required")
    private String dealerName;

    @NotNull(message = "Purchase rate is required")
    @Positive(message = "Purchase rate must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Purchase rate can have up to 8 digits and 2 decimal places")
    private BigDecimal purchaseRate;

    @NotNull(message = "Expiry date is required")
    private LocalDate expiryDate;

    public PharmaRequest() {
    }

    public PharmaRequest(String medicineName, String companyName,
            String dealerName, BigDecimal purchaseRate,
            LocalDate expiryDate) {
        this.medicineName = medicineName;
        this.companyName = companyName;
        this.dealerName = dealerName;
        this.purchaseRate = purchaseRate;
        this.expiryDate = expiryDate;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public void setMedicineName(String medicineName) {
        this.medicineName = medicineName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getDealerName() {
        return dealerName;
    }

    public void setDealerName(String dealerName) {
        this.dealerName = dealerName;
    }

    public BigDecimal getPurchaseRate() {
        return purchaseRate;
    }

    public void setPurchaseRate(BigDecimal purchaseRate) {
        this.purchaseRate = purchaseRate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }
}
