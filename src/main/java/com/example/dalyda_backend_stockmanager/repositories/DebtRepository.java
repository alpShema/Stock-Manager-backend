package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.Debt;
import com.example.dalyda_backend_stockmanager.entities.DebtStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebtRepository extends JpaRepository<Debt, UUID> {
    Optional<Debt> findByCustomerNameIgnoreCase(String customerName);
    Page<Debt> findByCustomerNameContainingIgnoreCase(String customerName, Pageable pageable);
    Page<Debt> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Debt> findByStatus(DebtStatus status, Pageable pageable);
}
