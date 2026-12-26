package com.pharma.pharmserv.Controllers;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.pharma.pharmserv.DTO.Request.BatchRequest;
import com.pharma.pharmserv.DTO.Request.StockChangeRequest;
import com.pharma.pharmserv.DTO.Response.BatchResponse;
import com.pharma.pharmserv.Services.StockService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/ms/batches")
@Tag(name = "Batches", description = "APIs for changing a batch and its stock")
public class BatchController {

    private final StockService stockService;

    public BatchController(StockService stockService) {
        this.stockService = stockService;
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Update batch details", description = "Quantity changes only through the stock API.")
    public void updateBatch(@PathVariable Integer id, @Valid @RequestBody BatchRequest request) {
        stockService.updateBatch(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a batch", description = "Also deletes its stock history.")
    public void deleteBatch(@PathVariable Integer id) {
        stockService.deleteBatch(id);
    }

    @PostMapping("/{id}/stock")
    @Operation(summary = "Change the stock of a batch", description = "Use PURCHASE for new stock, or ADJUSTMENT with a reason to correct it.")
    public BatchResponse changeStock(@PathVariable Integer id, @Valid @RequestBody StockChangeRequest request) {
        return stockService.changeStock(id, request);
    }
}