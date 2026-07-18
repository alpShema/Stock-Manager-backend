package com.example.dalyda_backend_stockmanager.mappers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.DebtDto;
import com.example.dalyda_backend_stockmanager.entities.Debt;
import com.example.dalyda_backend_stockmanager.entities.DebtAudit;
import com.example.dalyda_backend_stockmanager.entities.DebtStatus;
import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;

import java.math.BigDecimal;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

/** Utility class for converting between Debt entities and Debt DTOs. */
public class DebtMapper {

    private DebtMapper() {}

    /** Converts a Debt entity into a ViewDebtDto for returning in API responses. */
    public static DebtDto.ViewDebtDto toView(Debt d) {
        return new DebtDto.ViewDebtDto(
                d.getId(),
                d.getCustomerName(),
                d.getItemName(),
                d.getCurrency(),
                d.getRemainingAmount(),
                d.getStatus() != null ? d.getStatus().name() : null,
                d.getCreatedAt() != null ? d.getCreatedAt().toLocalDate() : null,
                d.getRecordedBy(),
                d.getLastUpdatedAt(),
                d.getLastUpdatedBy()
        );
    }

    /** Converts a DebtAudit entity into an AuditTrailDto for returning in audit trail responses. */
    public static AuditTrailDto toAuditDto(DebtAudit a) {
        return new AuditTrailDto(
                a.getAction(),
                a.getPerformedBy(),
                a.getPerformedAt(),
                a.getDetails());
    }

    /** Applies non-null fields from UpdateDebtDto onto an existing Debt entity; recalculates remainingAmount when amount changes. */
    public static void applyUpdate(Debt debt, DebtDto.UpdateDebtDto dto, String performedBy) {
        if (dto.getCustomerName() != null) debt.setCustomerName(dto.getCustomerName());
        if (dto.getAmount() != null) {
            // amount = new remaining owed; totalAmount is adjusted to keep history consistent
            debt.setRemainingAmount(dto.getAmount());
            debt.setTotalAmount(debt.getAmountPaid().add(dto.getAmount()));
            debt.setStatus(dto.getAmount().compareTo(BigDecimal.ZERO) == 0 ? DebtStatus.PAID : DebtStatus.PARTIALLY_PAID);
        }
        debt.setLastUpdatedBy(performedBy);
        debt.setLastUpdatedAt(LocalDateTime.now(ZoneId.systemDefault()));
    }

    /** Maps an AddDebtDto into a new Debt entity with PENDING status, zero amount paid, and remaining amount equal to the full total. */
    public static Debt toEntity(DebtDto.AddDebtDto dto, String recordedBy) {
        Debt debt = new Debt();
        debt.setCustomerName(dto.getCustomerName());
        debt.setItemName(dto.getItemName());
        debt.setCurrency(dto.getCurrency());
        debt.setTotalAmount(dto.getAmount());
        debt.setAmountPaid(BigDecimal.ZERO);
        debt.setRemainingAmount(dto.getAmount());
        debt.setStatus(DebtStatus.PENDING);
        debt.setRecordedBy(recordedBy);
        debt.setCreatedAt(LocalDateTime.now(ZoneId.systemDefault())); // set explicitly — @PrePersist won't fire because id is pre-assigned
        return debt;
    }

    /** Maps debt audit data into a DebtAudit entity ready to be persisted — records the debt ID, action type, performer, details, and timestamp. */
    public static DebtAudit toAuditEntity(UUID debtId, StockAuditAction action, String performedBy, String details) {
        DebtAudit debtaudit = new DebtAudit();
        debtaudit.setDebtId(debtId);
        debtaudit.setAction(action);
        debtaudit.setPerformedBy(performedBy);
        debtaudit.setDetails(details);
        debtaudit.setPerformedAt(LocalDateTime.now(ZoneId.systemDefault()));
        return debtaudit;
    }
}
