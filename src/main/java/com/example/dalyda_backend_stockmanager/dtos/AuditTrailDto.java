package com.example.dalyda_backend_stockmanager.dtos;

import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Generic audit trail DTO used by users, till, expense, advance, and debt audit endpoints.
 * StockAuditDto is kept separate because the stock audit needs to expose stockId for drill-down lookups.
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AuditTrailDto {
    private StockAuditAction action;
    private String performedBy;
    private LocalDateTime performedAt;
    private String details;
}
