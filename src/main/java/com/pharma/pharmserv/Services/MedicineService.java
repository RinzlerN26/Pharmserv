package com.pharma.pharmserv.Services;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.pharma.pharmserv.DTO.Request.MedicineRequest;
import com.pharma.pharmserv.DTO.Response.BatchResponse;
import com.pharma.pharmserv.DTO.Response.MedicineDetailResponse;
import com.pharma.pharmserv.DTO.Response.MedicineResponse;
import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Exception.CustomServiceException;
import com.pharma.pharmserv.Repositories.MedicineBatchRepository;
import com.pharma.pharmserv.Repositories.MedicineRepository;
import com.pharma.pharmserv.Repositories.SaleRepository;

@Service
public class MedicineService {

    private final CurrentUserService currentUser;
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final SaleRepository saleRepository;
    private final Clock clock;

    public MedicineService(
            CurrentUserService currentUser,
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            SaleRepository saleRepository,
            Clock clock) {
        this.currentUser = currentUser;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.saleRepository = saleRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<MedicineResponse> getMedicines(int page, int size, String search) {
        return medicineRepository.findSummaries(
                currentUser.get(), search.strip(), LocalDate.now(clock), PageRequest.of(page - 1, size));
    }

    @Transactional(readOnly = true)
    public MedicineDetailResponse getMedicine(Integer id) {
        LocalDate today = LocalDate.now(clock);
        MedicineResponse medicine = medicineRepository.findSummary(currentUser.get(), id, today)
                .orElseThrow(this::notFound);
        List<BatchResponse> batches = batchRepository.findByMedicineInExpiryOrder(id).stream()
                .map(batch -> BatchResponse.from(batch, today))
                .toList();
        return new MedicineDetailResponse(medicine, batches);
    }

    @Transactional
    public Integer addMedicine(MedicineRequest request) {
        Medicine medicine = new Medicine();
        medicine.setUser(currentUser.get());
        return save(medicine, request).getId();
    }

    @Transactional
    public void updateMedicine(Integer id, MedicineRequest request) {
        save(getOwnMedicine(id), request);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteMedicine(Integer id) {
        Medicine medicine = lockOwnMedicine(id);
        if (saleRepository.existsByMedicine(medicine)) {
            throw new CustomServiceException(
                    HttpStatus.CONFLICT, "This medicine has sales, so it cannot be deleted.");
        }
        medicineRepository.delete(Objects.requireNonNull(medicine));
    }

    Medicine getOwnMedicine(Integer id) {
        return medicineRepository.findByIdAndUser(id, currentUser.get())
                .orElseThrow(this::notFound);
    }

    Medicine lockOwnMedicine(Integer id) {
        return medicineRepository.findByIdAndUserForUpdate(id, currentUser.get())
                .orElseThrow(this::notFound);
    }

    private Medicine save(Medicine medicine, MedicineRequest request) {
        medicine.setName(request.name().strip());
        medicine.setCompanyName(request.companyName().strip());
        medicine.setLowStockLimit(request.lowStockLimit());
        try {
            return medicineRepository.saveAndFlush(medicine);
        } catch (DataIntegrityViolationException ex) {
            throw new CustomServiceException(
                    HttpStatus.CONFLICT, "You already have this medicine from this company.");
        }
    }

    private CustomServiceException notFound() {
        return new CustomServiceException(HttpStatus.NOT_FOUND, "Medicine not found.");
    }
}