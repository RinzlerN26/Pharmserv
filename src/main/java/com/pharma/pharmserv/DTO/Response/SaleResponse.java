package com.pharma.pharmserv.DTO.Response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.Sale;
import com.pharma.pharmserv.Entities.SaleItem;

public record SaleResponse(
        Integer id,
        Integer medicineId,
        String medicineName,
        String companyName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal total,
        Instant createdAt,
        List<SaleItemResponse> items) {

    public static SaleResponse from(Sale sale, List<SaleItem> items) {
        Medicine medicine = sale.getMedicine();
        return new SaleResponse(
                sale.getId(),
                medicine.getId(),
                medicine.getName(),
                medicine.getCompanyName(),
                sale.getQuantity(),
                sale.getUnitPrice(),
                sale.getUnitPrice().multiply(BigDecimal.valueOf(sale.getQuantity())),
                sale.getCreatedAt(),
                items.stream()
                        .map(item -> SaleItemResponse.of(item.getBatch(), item.getQuantity()))
                        .toList());
    }
}