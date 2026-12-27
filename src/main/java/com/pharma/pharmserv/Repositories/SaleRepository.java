package com.pharma.pharmserv.Repositories;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.pharma.pharmserv.Entities.Medicine;
import com.pharma.pharmserv.Entities.Sale;
import com.pharma.pharmserv.Entities.User;

public interface SaleRepository extends JpaRepository<Sale, Integer> {

    Optional<Sale> findByUserAndIdempotencyKey(User user, String idempotencyKey);

    @EntityGraph(attributePaths = "medicine")
    Page<Sale> findByUserOrderByIdDesc(User user, Pageable pageable);

    boolean existsByMedicine(Medicine medicine);
}