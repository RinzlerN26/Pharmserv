package com.pharma.pharmserv.Services;

import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.pharma.pharmserv.DTO.Request.SaleRequest;
import com.pharma.pharmserv.DTO.Response.SaleItemResponse;
import com.pharma.pharmserv.DTO.Response.SaleResponse;
import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.MedicineBatch;
import com.pharma.pharmserv.Entities.Sale;
import com.pharma.pharmserv.Entities.SaleItem;
import com.pharma.pharmserv.Entities.StockMovement;
import com.pharma.pharmserv.Entities.User;
import com.pharma.pharmserv.Enums.StockMovementType;
import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Repositories.MedicineBatchRepository;
import com.pharma.pharmserv.Repositories.SaleItemRepository;
import com.pharma.pharmserv.Repositories.SaleRepository;
import com.pharma.pharmserv.Repositories.StockMovementRepository;

@Service
public class SaleService {

    private record Allocation(MedicineBatch batch, int quantity) {
    }

    private final CurrentUserService currentUser;
    private final MedicineService medicineService;
    private final MedicineBatchRepository batchRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final StockMovementRepository movementRepository;
    private final Clock clock;

    public SaleService(
            CurrentUserService currentUser,
            MedicineService medicineService,
            MedicineBatchRepository batchRepository,
            SaleRepository saleRepository,
            SaleItemRepository saleItemRepository,
            StockMovementRepository movementRepository,
            Clock clock) {
        this.currentUser = currentUser;
        this.medicineService = medicineService;
        this.batchRepository = batchRepository;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.movementRepository = movementRepository;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SaleResponse sell(String idempotencyKey, SaleRequest request) {
        User user = currentUser.get();
        Medicine medicine = medicineService.lockOwnMedicine(request.medicineId());

        Sale earlierSale = saleRepository.findByUserAndIdempotencyKey(user, idempotencyKey).orElse(null);
        if (earlierSale != null) {
            return repeat(earlierSale, request);
        }

        List<Allocation> allocations = allocate(
                batchRepository.findSellableForUpdate(medicine, LocalDate.now(clock)), request.quantity());

        Sale sale = saleRepository.save(new Sale(
                user,
                medicine,
                request.quantity(),
                request.unitPrice().setScale(2, RoundingMode.UNNECESSARY),
                idempotencyKey));
        List<SaleItem> items = new ArrayList<>();
        for (Allocation allocation : allocations) {
            MedicineBatch batch = allocation.batch();
            batch.setQuantity(batch.getQuantity() - allocation.quantity());
            items.add(saleItemRepository.save(new SaleItem(sale, batch, allocation.quantity())));
            movementRepository.save(new StockMovement(
                    batch, StockMovementType.SALE, -allocation.quantity(), "Sale #" + sale.getId()));
        }
        return SaleResponse.from(sale, items);
    }

    @Transactional(readOnly = true)
    public List<SaleItemResponse> preview(Integer medicineId, int quantity) {
        Medicine medicine = medicineService.getOwnMedicine(medicineId);
        return allocate(batchRepository.findSellable(medicine, LocalDate.now(clock)), quantity).stream()
                .map(allocation -> SaleItemResponse.of(allocation.batch(), allocation.quantity()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<SaleResponse> getSales(int page, int size) {
        Page<Sale> sales = saleRepository.findByUserOrderByIdDesc(
                currentUser.get(), PageRequest.of(page - 1, size));
        Map<Integer, List<SaleItem>> itemsBySale = saleItemRepository.findBySales(sales.getContent()).stream()
                .collect(Collectors.groupingBy(item -> item.getSale().getId()));
        return sales.map(sale -> SaleResponse.from(sale, itemsBySale.get(sale.getId())));
    }

    private SaleResponse repeat(Sale sale, SaleRequest request) {
        boolean sameSale = sale.getMedicine().getId().equals(request.medicineId())
                && sale.getQuantity() == request.quantity()
                && sale.getUnitPrice().compareTo(request.unitPrice()) == 0;
        if (!sameSale) {
            throw new CustomServiceException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "This request was already used for a different sale.");
        }
        return SaleResponse.from(sale, saleItemRepository.findBySales(List.of(sale)));
    }

    private List<Allocation> allocate(List<MedicineBatch> batches, int quantity) {
        List<Allocation> allocations = new ArrayList<>();
        int remaining = quantity;
        for (MedicineBatch batch : batches) {
            if (remaining == 0) {
                break;
            }
            int taken = Math.min(remaining, batch.getQuantity());
            allocations.add(new Allocation(batch, taken));
            remaining -= taken;
        }
        if (remaining > 0) {
            throw new CustomServiceException(
                    HttpStatus.CONFLICT, "Only " + (quantity - remaining) + " available to sell.");
        }
        return allocations;
    }
}