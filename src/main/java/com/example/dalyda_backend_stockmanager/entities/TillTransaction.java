package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "till_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TillTransaction {
    @Id
    private UUID id = UUID.randomUUID();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TillTransactionType type;

    @Column(nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "sale_id")
    private UUID saleId; // set only for SALE_INCOME entries — used to reverse the entry when the sale is deleted

    @Column(nullable = false)
    private String recordedBy;

    @Column(nullable = false)
    private LocalDateTime transactionDate;

    @PrePersist
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (transactionDate == null) transactionDate = LocalDateTime.now(ZoneId.systemDefault());
    }
}
