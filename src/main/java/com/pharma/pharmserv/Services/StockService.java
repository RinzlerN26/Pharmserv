package com.pharma.pharmserv.Services;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.pharma.pharmserv.DTO.Request.AddBatchRequest;
import com.pharma.pharmserv.DTO.Request.BatchRequest;
import com.pharma.pharmserv.DTO.Request.StockChangeRequest;
import com.pharma.pharmserv.DTO.Response.BatchResponse;
import com.pharma.pharmserv.DTO.Response.StockMovementResponse;
import com.pharma.pharmserv.Entities.MedicineBatch;
import com.pharma.pharmserv.Entities.StockMovement;
import com.pharma.pharmserv.Enums.StockMovementType;
import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Repositories.MedicineBatchRepository;
import com.pharma.pharmserv.Repositories.SaleItemRepository;
import com.pharma.pharmserv.Repositories.StockMovementRepository;

@Service
public class StockService {

    private static final int MAX_BATCH_QUANTITY = 1_000_000;

    private final CurrentUserService currentUser;
    private final MedicineService medicineService;
    private final MedicineBatchRepository batchRepository;
    private final StockMovementRepository movementRepository;
    private final SaleItemRepository saleItemRepository;
    private final Clock clock;

    public StockService(
            CurrentUserService currentUser,
            MedicineService medicineService,
            MedicineBatchRepository batchRepository,
            StockMovementRepository movementRepository,
            SaleItemRepository saleItemRepository,
            Clock clock) {
        this.currentUser = currentUser;
        this.medicineService = medicineService;
        this.batchRepository = batchRepository;
        this.movementRepository = movementRepository;
        this.saleItemRepository = saleItemRepository;
        this.clock = clock;
    }

    @Transactional
    public BatchResponse addBatch(Integer medicineId, AddBatchRequest request) {
        MedicineBatch batch = new MedicineBatch();
        batch.setMedicine(medicineService.lockOwnMedicine(medicineId));
        batch.setQuantity(request.quantity());
        saveDetails(batch, request.batch());
        movementRepository.save(
                new StockMovement(batch, StockMovementType.PURCHASE, request.quantity(), null));
        return toResponse(batch);
    }

    @Transactional
    public void updateBatch(Integer batchId, BatchRequest request) {
        saveDetails(lockOwnBatch(batchId), request);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteBatch(Integer batchId) {
        MedicineBatch batch = lockOwnBatch(batchId);
        if (saleItemRepository.existsByBatch(batch)) {
            throw new CustomServiceException(
                    HttpStatus.CONFLICT, "This batch has sales, so it cannot be deleted.");
        }
        batchRepository.delete(Objects.requireNonNull(batch));
    }

    @Transactional
    public BatchResponse changeStock(Integer batchId, StockChangeRequest request) {
        checkTypeRules(request);
        MedicineBatch batch = lockOwnBatch(batchId);

        int quantity = batch.getQuantity() + request.quantityChange();
        if (quantity < 0) {
            throw new CustomServiceException(
                    HttpStatus.CONFLICT, "Only " + batch.getQuantity() + " in stock.");
        }
        if (quantity > MAX_BATCH_QUANTITY) {
            throw badRequest("A batch cannot have more than " + MAX_BATCH_QUANTITY + " in stock.");
        }

        batch.setQuantity(quantity);
        movementRepository.save(
                new StockMovement(batch, request.type(), request.quantityChange(), request.reason()));
        return toResponse(batch);
    }

    @Transactional(readOnly = true)
    public Page<StockMovementResponse> getHistory(Integer medicineId, int page, int size) {
        return movementRepository.findHistory(
                medicineService.getOwnMedicine(medicineId), PageRequest.of(page - 1, size));
    }

    private MedicineBatch lockOwnBatch(Integer batchId) {
        if (!batchRepository.existsByIdAndMedicineUser(batchId, currentUser.get())) {
            throw batchNotFound();
        }
        return batchRepository.findByIdForUpdate(batchId).orElseThrow(this::batchNotFound);
    }

    private void checkTypeRules(StockChangeRequest request) {
        switch (request.type()) {
            case PURCHASE -> {
                if (request.quantityChange() <= 0) {
                    throw badRequest("Purchase quantity must be greater than 0");
                }
            }
            case ADJUSTMENT -> {
                if (request.quantityChange() == 0) {
                    throw badRequest("Quantity cannot be 0");
                }
                if (request.reason() == null || request.reason().isBlank()) {
                    throw badRequest("Reason is required for an adjustment");
                }
            }
            default -> throw badRequest("Type must be PURCHASE or ADJUSTMENT");
        }
    }

    private void saveDetails(MedicineBatch batch, BatchRequest request) {
        batch.setBatchNumber(request.batchNumber().strip());
        batch.setDealerName(request.dealerName().strip());
        batch.setPurchaseRate(request.purchaseRate());
        batch.setExpiryDate(request.expiryDate());
        try {
            batchRepository.saveAndFlush(batch);
        } catch (DataIntegrityViolationException ex) {
            throw new CustomServiceException(
                    HttpStatus.CONFLICT, "This medicine already has a batch with this number.");
        }
    }

    private BatchResponse toResponse(MedicineBatch batch) {
        return BatchResponse.from(batch, LocalDate.now(clock));
    }

    private CustomServiceException batchNotFound() {
        return new CustomServiceException(HttpStatus.NOT_FOUND, "Batch not found.");
    }

    private CustomServiceException badRequest(String message) {
        return new CustomServiceException(HttpStatus.BAD_REQUEST, message);
    }
}