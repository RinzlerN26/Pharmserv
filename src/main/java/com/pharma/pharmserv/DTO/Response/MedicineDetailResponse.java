package com.pharma.pharmserv.DTO.Response;

import java.util.List;

public record MedicineDetailResponse(
        MedicineResponse medicine,
        List<BatchResponse> batches) {
}