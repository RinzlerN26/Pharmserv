package com.pharma.pharmserv.Repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.pharma.pharmserv.Entities.MedicineBatch;
import com.pharma.pharmserv.Entities.Sale;
import com.pharma.pharmserv.Entities.SaleItem;

public interface SaleItemRepository extends JpaRepository<SaleItem, Integer> {

    @Query("SELECT i FROM SaleItem i JOIN FETCH i.batch WHERE i.sale IN :sales ORDER BY i.id")
    List<SaleItem> findBySales(@Param("sales") List<Sale> sales);

    boolean existsByBatch(MedicineBatch batch);
}