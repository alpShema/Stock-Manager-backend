package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.DebtDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.entities.*;
import com.example.dalyda_backend_stockmanager.exceptions.BusinessException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.mappers.DebtMapper;
import com.example.dalyda_backend_stockmanager.repositories.*;
import com.example.dalyda_backend_stockmanager.services.DebtService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Handles all business logic for customer debt management. */
@Service
@RequiredArgsConstructor
public class DebtServiceImpl implements DebtService {

    private final DebtRepository debtRepository;
    private final DebtAuditRepository debtAuditRepository;
    private final PageServiceImpl pageService;

    /**
     * Records a new debt for the customer. If a debt already exists for that customer name
     * (case-insensitive), the new amount is added to the existing record instead of creating a duplicate.
     * If the existing debt was PAID, its status is reset to PARTIALLY_PAID.
     */
    @Override
    @Transactional
    public DebtDto.ViewDebtDto addDebt(DebtDto.AddDebtDto dto, String recordedBy) {
        var existing = debtRepository.findByCustomerNameIgnoreCase(dto.getCustomerName()); // check if this customer already has a debt
        if (existing.isPresent()) {
            Debt debt = existing.get();
            BigDecimal newTotal = debt.getTotalAmount().add(dto.getAmount()); // accumulate on top of the existing total
            debt.setTotalAmount(newTotal);
            debt.setRemainingAmount(newTotal.subtract(debt.getAmountPaid())); // recalculate remaining after the new total
            if (debt.getStatus() == DebtStatus.PAID) debt.setStatus(DebtStatus.PARTIALLY_PAID); // re-open a settled debt
            debt.setLastUpdatedBy(recordedBy);
            debt.setLastUpdatedAt(LocalDateTime.now());
            debtRepository.save(debt);
            logAudit(debt.getId(), StockAuditAction.UPDATE, recordedBy,
                    "Debt of " + dto.getAmount() + " added to existing debt for customer " + dto.getCustomerName());
            return DebtMapper.toView(debt);
        }
        // no existing debt — create a fresh record
        Debt debt = DebtMapper.toEntity(dto, recordedBy);
        debtRepository.save(debt);
        logAudit(debt.getId(), StockAuditAction.ADD, recordedBy,
                "Debt of " + dto.getAmount() + " added for customer " + dto.getCustomerName());
        return DebtMapper.toView(debt);
    }

    /** Updates the customer name or total amount on an existing debt. Only non-null fields are changed. */
    @Override
    @Transactional
    public DebtDto.ViewDebtDto updateDebt(UUID id, DebtDto.UpdateDebtDto dto, String performedBy) {
        Debt debt = findById(id); // throws ResourceNotFoundException if not found
        DebtMapper.applyUpdate(debt, dto, performedBy); // applies only non-null fields from dto
        debtRepository.save(debt);
        logAudit(id, StockAuditAction.UPDATE, performedBy, "Debt updated for " + debt.getCustomerName());
        return DebtMapper.toView(debt);
    }

    /**
     * Records a payment against an existing debt. Updates amountPaid and recalculates remainingAmount.
     * Status transitions automatically: PENDING → PARTIALLY_PAID → PAID.
     * Throws BusinessException if the payment exceeds the remaining balance.
     */
    @Override
    @Transactional
    public DebtDto.ViewDebtDto payDebt(UUID id, DebtDto.PayDebtDto dto, String performedBy) {
        Debt debt = findById(id); // throws ResourceNotFoundException if not found
        BigDecimal newPaid = debt.getAmountPaid().add(dto.getAmountPaid()); // running total of all payments made
        if (newPaid.compareTo(debt.getTotalAmount()) > 0) { // guard: payment cannot exceed the total owed
            throw new BusinessException("Payment amount of " + dto.getAmountPaid() + " exceeds the remaining debt of " + debt.getRemainingAmount() + ".");
        }
        debt.setAmountPaid(newPaid);
        BigDecimal remaining = debt.getTotalAmount().subtract(newPaid); // recalculate how much is still owed
        debt.setRemainingAmount(remaining);
        debt.setStatus(remaining.compareTo(BigDecimal.ZERO) == 0 ? DebtStatus.PAID : DebtStatus.PARTIALLY_PAID); // auto-advance status
        debt.setLastUpdatedBy(performedBy);
        debt.setLastUpdatedAt(LocalDateTime.now());
        debtRepository.save(debt);
        logAudit(id, StockAuditAction.UPDATE, performedBy,
                "Payment of " + dto.getAmountPaid() + " recorded for " + debt.getCustomerName() + ". Remaining: " + remaining);
        return DebtMapper.toView(debt);
    }

    /** Permanently deletes a debt record after logging the deletion in the audit trail. */
    @Override
    @Transactional
    public void deleteDebt(UUID id, String performedBy) {
        Debt debt = findById(id); // throws ResourceNotFoundException if not found
        logAudit(id, StockAuditAction.DELETE, performedBy,
                "Debt deleted for " + debt.getCustomerName() + " (amount: " + debt.getTotalAmount() + ")");
        debtRepository.delete(debt);
    }

    /** Returns a paginated list of all debts ordered by creation date descending. */
    @Override
    public Page<DebtDto.ViewDebtDto> getAllDebts(PageDto pageDto) {
        return debtRepository.findAllByOrderByCreatedAtDesc(pageService.getPageable(pageDto))
                .map(DebtMapper::toView); // convert each entity to the full view DTO
    }

    /** Returns a paginated list of debts whose customer name partially matches the given value. */
    @Override
    public Page<DebtDto.ViewDebtDto> searchByCustomer(String customerName, PageDto pageDto) {
        return debtRepository.findByCustomerNameContainingIgnoreCase(customerName, pageService.getPageable(pageDto))
                .map(DebtMapper::toView); // convert each entity to the full view DTO
    }

    /** Returns a paginated list of debts filtered by the given status (PENDING, PARTIALLY_PAID, or PAID). */
    @Override
    public Page<DebtDto.ViewDebtDto> getByStatus(DebtStatus status, PageDto pageDto) {
        return debtRepository.findByStatus(status, pageService.getPageable(pageDto))
                .map(DebtMapper::toView); // convert each entity to the full view DTO
    }

    /** Returns a paginated audit trail of all actions performed on any debt record. */
    @Override
    public Page<AuditTrailDto> getDebtAuditTrail(PageDto pageDto) {
        return debtAuditRepository
                .findAllByOrderByPerformedAtDesc(pageService.getPageable(pageDto))
                .map(DebtMapper::toAuditDto); // convert each audit entity to the generic audit DTO
    }

    /** Fetches a debt by ID or throws ResourceNotFoundException if not found. */
    private Debt findById(UUID id) {
        return debtRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Debt not found"));
    }

    /** Saves an audit entry recording who performed what action on which debt and when. */
    private void logAudit(UUID debtId, StockAuditAction action, String performedBy, String details) {
        debtAuditRepository.save(DebtMapper.toAuditEntity(debtId, action, performedBy, details));
    }
}
