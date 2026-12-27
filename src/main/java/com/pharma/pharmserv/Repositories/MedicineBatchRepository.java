package com.pharma.pharmserv.Repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.MedicineBatch;
import com.pharma.pharmserv.Entities.User;

import jakarta.persistence.LockModeType;

public interface MedicineBatchRepository extends JpaRepository<MedicineBatch, Integer> {

    String SELECT_SELLABLE = """
            SELECT b FROM MedicineBatch b
            WHERE b.medicine = :medicine AND b.quantity > 0 AND b.expiryDate >= :today
            ORDER BY b.expiryDate, b.id
            """;

    @Query("""
            SELECT b FROM MedicineBatch b
            WHERE b.medicine.id = :medicineId
            ORDER BY b.expiryDate ASC NULLS LAST, b.id
            """)
    List<MedicineBatch> findByMedicineInExpiryOrder(@Param("medicineId") Integer medicineId);

    boolean existsByIdAndMedicineUser(Integer id, User user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM MedicineBatch b WHERE b.id = :id")
    Optional<MedicineBatch> findByIdForUpdate(@Param("id") Integer id);

    @Query(SELECT_SELLABLE)
    List<MedicineBatch> findSellable(@Param("medicine") Medicine medicine, @Param("today") LocalDate today);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(SELECT_SELLABLE)
    List<MedicineBatch> findSellableForUpdate(@Param("medicine") Medicine medicine, @Param("today") LocalDate today);
}