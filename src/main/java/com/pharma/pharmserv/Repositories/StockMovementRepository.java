package com.pharma.pharmserv.Repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.pharma.pharmserv.DTO.Response.StockMovementResponse;
import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.StockMovement;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query("""
            SELECT new com.pharma.pharmserv.DTO.Response.StockMovementResponse(
                s.id, s.batch.batchNumber, s.type, s.quantityChange, s.quantityAfter, s.reason, s.createdAt)
            FROM StockMovement s
            WHERE s.batch.medicine = :medicine
            ORDER BY s.id DESC
            """)
    Page<StockMovementResponse> findHistory(@Param("medicine") Medicine medicine, Pageable pageable);
}