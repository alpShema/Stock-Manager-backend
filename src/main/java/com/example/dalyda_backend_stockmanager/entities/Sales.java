package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** JPA entity representing a single sale transaction — one stock item sold at a manually entered price and quantity. */
@Entity
@Table(name = "sales")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Sales {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    private String weight;
    private String containerName;

    @Column(nullable = false)
    private String recordedBy;
}
