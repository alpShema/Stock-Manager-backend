package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.Advance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AdvanceRepository extends JpaRepository<Advance, UUID> {
    Optional<Advance> findByCustomerNameIgnoreCase(String customerName);
    Page<Advance> findByCustomerNameContainingIgnoreCase(String customerName, Pageable pageable);
    Page<Advance> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
