package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.TillTransactionAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TillTransactionAuditRepository extends JpaRepository<TillTransactionAudit, UUID> {
    Page<TillTransactionAudit> findByTransactionIdOrderByPerformedAtDesc(UUID transactionId, Pageable pageable);
    Page<TillTransactionAudit> findAllByOrderByPerformedAtDesc(Pageable pageable);
}
