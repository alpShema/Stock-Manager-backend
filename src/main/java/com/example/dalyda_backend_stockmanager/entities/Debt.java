package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** JPA entity representing a customer debt. Status progresses automatically: PENDING → PARTIALLY_PAID → PAID as payments are recorded via payDebt. */
@Entity
@Table(name = "debts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Debt {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private String customerName;

    private String itemName;

    @Enumerated(EnumType.STRING)
    private Currency currency;

    @Column(nullable = false)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal remainingAmount;

    // tracks repayment progress — updated automatically each time a payment is recorded
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DebtStatus status = DebtStatus.PENDING;

    @Column(nullable = false)
    private String recordedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime lastUpdatedAt;
    private String lastUpdatedBy;

    @PrePersist // auto-sets createdAt, amountPaid, remainingAmount, and status before the first DB insert
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (amountPaid == null) amountPaid = BigDecimal.ZERO;
        if (remainingAmount == null) remainingAmount = totalAmount;
        if (status == null) status = DebtStatus.PENDING;
    }
}
