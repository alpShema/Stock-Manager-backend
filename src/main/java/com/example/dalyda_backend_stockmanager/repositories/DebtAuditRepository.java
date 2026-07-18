package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.DebtAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DebtAuditRepository extends JpaRepository<DebtAudit, UUID> {
    Page<DebtAudit> findAllByOrderByPerformedAtDesc(Pageable pageable);

}
