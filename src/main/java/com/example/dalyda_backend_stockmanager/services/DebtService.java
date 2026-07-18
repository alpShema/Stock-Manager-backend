package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.DebtDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.entities.DebtStatus;
import org.springframework.data.domain.Page;

import java.util.UUID;

/** Defines all customer debt operations including creation, payment, querying, and auditing. */
public interface DebtService {

    /**
     * Records a new debt for the customer. If a debt already exists for that customer name,
     * the amount is added to their existing record instead of creating a duplicate.
     */
    DebtDto.ViewDebtDto addDebt(DebtDto.AddDebtDto dto, String recordedBy);

    /** Updates the customer name or amount on an existing debt record. */
    DebtDto.ViewDebtDto updateDebt(UUID id, DebtDto.UpdateDebtDto dto, String performedBy);

    /**
     * Records a payment against an existing debt. Updates the status automatically:
     * PENDING → PARTIALLY_PAID → PAID. Throws if the payment exceeds the remaining balance.
     */
    DebtDto.ViewDebtDto payDebt(UUID id, DebtDto.PayDebtDto dto, String performedBy);

    /** Permanently deletes a debt record and logs the action in the audit trail. */
    void deleteDebt(UUID id, String performedBy);

    /** Returns a paginated list of all debts ordered by creation date descending. */
    Page<DebtDto.ViewDebtDto> getAllDebts(PageDto pageDto);

    /** Returns a paginated list of debts whose customer name partially matches the given value. */
    Page<DebtDto.ViewDebtDto> searchByCustomer(String customerName, PageDto pageDto);

    /** Returns a paginated list of debts filtered by the given status (PENDING, PARTIALLY_PAID, or PAID). */
    Page<DebtDto.ViewDebtDto> getByStatus(DebtStatus status, PageDto pageDto);

    /** Returns a paginated audit trail of all debt actions ordered by date descending. */
    Page<AuditTrailDto> getDebtAuditTrail(PageDto pageDto);

}
