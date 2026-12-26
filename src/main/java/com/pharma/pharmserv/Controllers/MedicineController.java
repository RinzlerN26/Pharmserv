package com.pharma.pharmserv.Controllers;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.pharma.pharmserv.DTO.Request.AddBatchRequest;
import com.pharma.pharmserv.DTO.Request.MedicineRequest;
import com.pharma.pharmserv.DTO.Response.BatchResponse;
import com.pharma.pharmserv.DTO.Response.MedicineDetailResponse;
import com.pharma.pharmserv.DTO.Response.MedicineResponse;
import com.pharma.pharmserv.DTO.Response.StockMovementResponse;
import com.pharma.pharmserv.Services.MedicineService;
import com.pharma.pharmserv.Services.StockService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/ms/medicines")
@Tag(name = "Medicines", description = "APIs for medicines, their batches and stock history")
public class MedicineController {

    private final MedicineService medicineService;
    private final StockService stockService;

    public MedicineController(MedicineService medicineService, StockService stockService) {
        this.medicineService = medicineService;
        this.stockService = stockService;
    }

    @GetMapping
    @Operation(summary = "List your medicines with their stock", description = "Search matches the medicine, company or dealer name.")
    public Page<MedicineResponse> getMedicines(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "Page must be at least 1") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot be more than 100") int size,
            @RequestParam(defaultValue = "") String search) {
        return medicineService.getMedicines(page, size, search);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one medicine with its batches", description = "Batches that expire first come first.")
    public MedicineDetailResponse getMedicine(@PathVariable Integer id) {
        return medicineService.getMedicine(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a medicine")
    public Map<String, Integer> addMedicine(@Valid @RequestBody MedicineRequest request) {
        return Map.of("id", medicineService.addMedicine(request));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Update a medicine")
    public void updateMedicine(@PathVariable Integer id, @Valid @RequestBody MedicineRequest request) {
        medicineService.updateMedicine(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a medicine", description = "Also deletes its batches and stock history.")
    public void deleteMedicine(@PathVariable Integer id) {
        medicineService.deleteMedicine(id);
    }

    @PostMapping("/{id}/batches")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a batch with its first stock")
    public BatchResponse addBatch(@PathVariable Integer id, @Valid @RequestBody AddBatchRequest request) {
        return stockService.addBatch(id, request);
    }

    @GetMapping("/{id}/stock-history")
    @Operation(summary = "Get the stock history of a medicine", description = "Newest changes come first.")
    public Page<StockMovementResponse> getStockHistory(
            @PathVariable Integer id,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "Page must be at least 1") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot be more than 100") int size) {
        return stockService.getHistory(id, page, size);
    }
}