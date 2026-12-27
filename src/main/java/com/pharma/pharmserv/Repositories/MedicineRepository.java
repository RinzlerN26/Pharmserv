package com.pharma.pharmserv.Repositories;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.pharma.pharmserv.DTO.Response.MedicineResponse;
import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.User;

import jakarta.persistence.LockModeType;

public interface MedicineRepository extends JpaRepository<Medicine, Integer> {

        String SELECT_SUMMARY = """
                        SELECT new com.pharma.pharmserv.DTO.Response.MedicineResponse(
                            m.id, m.name, m.companyName, m.lowStockLimit,
                            COALESCE(SUM(b.quantity), 0L),
                            COALESCE(SUM(CASE WHEN b.expiryDate >= :today THEN b.quantity ELSE 0 END), 0L),
                            MIN(CASE WHEN b.quantity > 0 THEN b.expiryDate END))
                        FROM Medicine m
                        LEFT JOIN MedicineBatch b ON b.medicine = m
                        """;

        String GROUP_BY_MEDICINE = " GROUP BY m.id, m.name, m.companyName, m.lowStockLimit";

        String MATCHES_SEARCH = """
                         WHERE m.user = :user
                         AND (LOWER(m.name) LIKE LOWER(CONCAT('%', :search, '%'))
                             OR LOWER(m.companyName) LIKE LOWER(CONCAT('%', :search, '%'))
                             OR EXISTS (
                                 SELECT 1 FROM MedicineBatch d
                                 WHERE d.medicine = m
                                 AND LOWER(d.dealerName) LIKE LOWER(CONCAT('%', :search, '%'))))
                        """;

        @Query(value = SELECT_SUMMARY + MATCHES_SEARCH + GROUP_BY_MEDICINE
                        + " ORDER BY m.name, m.id", countQuery = "SELECT COUNT(m) FROM Medicine m" + MATCHES_SEARCH)
        Page<MedicineResponse> findSummaries(
                        @Param("user") User user,
                        @Param("search") String search,
                        @Param("today") LocalDate today,
                        Pageable pageable);

        @Query(SELECT_SUMMARY + " WHERE m.user = :user AND m.id = :id" + GROUP_BY_MEDICINE)
        Optional<MedicineResponse> findSummary(
                        @Param("user") User user,
                        @Param("id") Integer id,
                        @Param("today") LocalDate today);

        Optional<Medicine> findByIdAndUser(Integer id, User user);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT m FROM Medicine m WHERE m.id = :id AND m.user = :user")
        Optional<Medicine> findByIdAndUserForUpdate(@Param("id") Integer id, @Param("user") User user);
}