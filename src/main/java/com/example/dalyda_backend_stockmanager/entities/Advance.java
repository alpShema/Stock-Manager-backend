package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** JPA entity representing a customer advance payment. If a customer already has an advance, the new amount is added to their existing record. */
@Entity
@Table(name = "advances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Advance {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private String customerName;

    @Enumerated(EnumType.STRING)
    private Currency currency;

    private String saleCode;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String recordedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime lastUpdatedAt;
    private String lastUpdatedBy;

    @PrePersist // auto-sets createdAt and date to now before the first DB insert if not already provided
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (date == null) date = LocalDate.now();
    }
}
