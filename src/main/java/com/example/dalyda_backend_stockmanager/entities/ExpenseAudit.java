package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/** Audit log entry recording every ADD/DELETE action performed on an Expense record. */
@Entity
@Table(name = "expense_audit")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseAudit {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private UUID expenseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockAuditAction action;

    @Column(nullable = false)
    private String performedBy;

    @Column(nullable = false)
    private LocalDateTime performedAt;

    @Column(columnDefinition = "TEXT")
    private String details;

    @PrePersist // auto-sets performedAt to now before the first DB insert so audit timestamps are always populated
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (performedAt == null) performedAt = LocalDateTime.now();
    }
}
