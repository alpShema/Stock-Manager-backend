package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "till_transaction_audit")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TillTransactionAudit {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private UUID transactionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockAuditAction action;

    @Column(nullable = false)
    private String performedBy;

    @Column(nullable = false)
    private LocalDateTime performedAt;

    @Column(columnDefinition = "TEXT")
    private String details;

    @PrePersist
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (performedAt == null) performedAt = LocalDateTime.now();
    }
}
