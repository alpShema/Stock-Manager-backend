package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.AdvanceDto;
import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.entities.*;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.mappers.AdvanceMapper;
import com.example.dalyda_backend_stockmanager.repositories.*;
import com.example.dalyda_backend_stockmanager.services.AdvanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Handles all business logic for customer advance management. */
@Service
@RequiredArgsConstructor
public class AdvanceServiceImpl implements AdvanceService {

    private final AdvanceRepository advanceRepository;
    private final AdvanceAuditRepository advanceAuditRepository;
    private final PageServiceImpl pageService;

    /**
     * Creates a new advance for the customer. If an advance already exists for that customer name
     * (case-insensitive), the new amount is added to the existing record instead of creating a duplicate.
     * The date is always set to today by the server — it cannot be set by the caller.
     */
    @Override
    @Transactional
    public AdvanceDto.ViewAdvanceDto addAdvance(AdvanceDto.AddAdvanceDto dto, String recordedBy) {
        var existing = advanceRepository.findByCustomerNameIgnoreCase(dto.getCustomerName()); // check if this customer already has an advance
        if (existing.isPresent()) {
            Advance advance = existing.get();
            advance.setAmount(advance.getAmount().add(dto.getAmount())); // add the new amount on top of the existing one
            advance.setLastUpdatedBy(recordedBy);
            advance.setLastUpdatedAt(LocalDateTime.now());
            advanceRepository.save(advance);
            logAudit(advance.getId(), StockAuditAction.UPDATE, recordedBy,
                    "Advance of $" + dto.getAmount() + " added to existing advance for " + dto.getCustomerName() + ". New total: $" + advance.getAmount());
            return AdvanceMapper.toView(advance);
        }
        // no existing advance — create a fresh record
        Advance advance = AdvanceMapper.toEntity(dto, recordedBy);
        advanceRepository.save(advance);
        logAudit(advance.getId(), StockAuditAction.ADD, recordedBy,
                "Advance created for " + dto.getCustomerName() + ". Amount: $" + dto.getAmount());
        return AdvanceMapper.toView(advance);
    }

    /** Updates the customer name or amount on an existing advance. Only non-null fields are changed. */
    @Override
    @Transactional
    public AdvanceDto.ViewAdvanceDto updateAdvance(UUID id, AdvanceDto.UpdateAdvanceDto dto, String performedBy) {
        Advance advance = findById(id); // throws ResourceNotFoundException if not found
        AdvanceMapper.applyUpdate(advance, dto, performedBy); // applies only non-null fields from dto
        advanceRepository.save(advance);
        logAudit(id, StockAuditAction.UPDATE, performedBy,
                "Advance updated for " + advance.getCustomerName() + ". New amount: $" + advance.getAmount());
        return AdvanceMapper.toView(advance);
    }

    /** Permanently deletes an advance record after logging the deletion in the audit trail. */
    @Override
    @Transactional
    public void deleteAdvance(UUID id, String performedBy) {
        Advance advance = findById(id); // throws ResourceNotFoundException if not found
        logAudit(id, StockAuditAction.DELETE, performedBy,
                "Advance deleted for " + advance.getCustomerName() + " (amount: " + advance.getAmount() + ")");
        advanceRepository.delete(advance);
    }

    /** Returns a flat list of all advances with only customer name and amount — used for summary views. */
    @Override
    public List<AdvanceDto.AdvanceSummaryDto> getAllAdvancesSummary() {
        return advanceRepository.findAll().stream()
                .map(AdvanceMapper::toSummary) // map each entity to the lightweight summary DTO
                .toList();
    }

    /** Returns a paginated list of all advances ordered by creation date descending. */
    @Override
    public Page<AdvanceDto.ViewAdvanceDto> getAllAdvances(PageDto pageDto) {
        return advanceRepository.findAllByOrderByCreatedAtDesc(pageService.getPageable(pageDto))
                .map(AdvanceMapper::toView); // convert each entity to the full view DTO
    }

    /** Returns a paginated list of advances whose customer name partially matches the given value. */
    @Override
    public Page<AdvanceDto.ViewAdvanceDto> searchByCustomer(String customerName, PageDto pageDto) {
        return advanceRepository.findByCustomerNameContainingIgnoreCase(customerName, pageService.getPageable(pageDto))
                .map(AdvanceMapper::toView); // convert each entity to the full view DTO
    }

    /** Returns a paginated audit trail of all actions performed on any advance record. */
    @Override
    public Page<AuditTrailDto> getAdvanceAuditTrail(PageDto pageDto) {
        return advanceAuditRepository
                .findAllByOrderByPerformedAtDesc(pageService.getPageable(pageDto))
                .map(AdvanceMapper::toAuditDto); // convert each audit entity to the generic audit DTO
    }

    /** Fetches an advance by ID or throws ResourceNotFoundException if not found. */
    private Advance findById(UUID id) {
        return advanceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Advance not found"));
    }

    /** Saves an audit entry recording who performed what action on which advance and when. */
    private void logAudit(UUID advanceId, StockAuditAction action, String performedBy, String details) {
        advanceAuditRepository.save(AdvanceMapper.toAuditEntity(advanceId, action, performedBy, details));
    }
}
