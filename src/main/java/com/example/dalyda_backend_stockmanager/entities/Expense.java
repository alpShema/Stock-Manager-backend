package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** JPA entity representing a business expense — automatically creates a corresponding EXPENSE debit entry in the till when saved. */
@Entity
@Table(name = "expenses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Expense {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;

    @Column(nullable = false)
    private String recordedBy;

    @Column(nullable = false)
    private LocalDateTime expenseDate;

    @PrePersist // auto-sets expenseDate to now before the first DB insert if not already provided
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (expenseDate == null) expenseDate = LocalDateTime.now();
    }
}
