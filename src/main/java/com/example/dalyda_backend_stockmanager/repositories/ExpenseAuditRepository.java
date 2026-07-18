package com.example.dalyda_backend_stockmanager.repositories;

import com.example.dalyda_backend_stockmanager.entities.ExpenseAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ExpenseAuditRepository extends JpaRepository<ExpenseAudit, UUID> {
    Page<ExpenseAudit> findByExpenseIdOrderByPerformedAtDesc(UUID expenseId, Pageable pageable);
    Page<ExpenseAudit> findAllByOrderByPerformedAtDesc(Pageable pageable);
}
