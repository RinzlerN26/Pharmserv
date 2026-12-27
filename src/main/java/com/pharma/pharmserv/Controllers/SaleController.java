package com.pharma.pharmserv.Controllers;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.pharma.pharmserv.DTO.Request.SaleRequest;
import com.pharma.pharmserv.DTO.Response.SaleItemResponse;
import com.pharma.pharmserv.DTO.Response.SaleResponse;
import com.pharma.pharmserv.Services.SaleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/ms/sales")
@Tag(name = "Sales", description = "APIs for selling medicines and viewing past sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Sell a medicine", description = "Takes stock from the batches that expire first. "
            + "Sending the same Idempotency-Key again returns the first sale instead of selling twice.")
    public SaleResponse sell(
            @RequestHeader("Idempotency-Key") @NotBlank(message = "Idempotency-Key is required") @Size(max = 64, message = "Idempotency-Key can have up to 64 characters") String idempotencyKey,
            @Valid @RequestBody SaleRequest request) {
        return saleService.sell(idempotencyKey, request);
    }

    @GetMapping("/preview")
    @Operation(summary = "Preview which batches a sale would use", description = "Does not reserve stock.")
    public List<SaleItemResponse> preview(
            @RequestParam Integer medicineId,
            @RequestParam @Min(value = 1, message = "Quantity must be greater than 0") @Max(value = 1_000_000, message = "Quantity cannot be more than 1000000") int quantity) {
        return saleService.preview(medicineId, quantity);
    }

    @GetMapping
    @Operation(summary = "List your sales", description = "Newest sales come first.")
    public Page<SaleResponse> getSales(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "Page must be at least 1") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot be more than 100") int size) {
        return saleService.getSales(page, size);
    }
}