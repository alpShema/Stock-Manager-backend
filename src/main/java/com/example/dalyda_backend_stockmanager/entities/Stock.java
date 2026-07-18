package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** JPA entity representing a stock item in the inventory — identified by a unique code, grouped by container and weight, with a minimum sale price. */
@Entity
@Table(name = "stock")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Stock {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "container_name", nullable = false)
    private String containerName;

    @Column(nullable = false)
    private String weight;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private String recordedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private String lastUpdatedBy;
    private LocalDateTime lastUpdatedAt;

    public Stock(String code, String name, String containerName, Integer quantity, String weight, BigDecimal price, String recordedBy) {
        this.code = code;
        this.name = name;
        this.containerName = containerName;
        this.quantity = quantity;
        this.weight = weight;
        this.price = price;
        this.recordedBy = recordedBy;
    }

    @PrePersist // auto-sets id and createdAt before the first DB insert
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
