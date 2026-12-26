package com.pharma.pharmserv.Repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.pharma.pharmserv.Entities.MedicineBatch;
import com.pharma.pharmserv.Entities.User;

import jakarta.persistence.LockModeType;

public interface MedicineBatchRepository extends JpaRepository<MedicineBatch, Integer> {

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
}