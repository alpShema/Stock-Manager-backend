package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.AdvanceDto;
import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

/** Defines all customer advance operations including creation, querying, and auditing. */
public interface AdvanceService {

    /**
     * Records a new advance for the customer. If an advance already exists for that customer name,
     * the amount is added to their existing record instead of creating a duplicate.
     * The date is always set to today by the server.
     */
    AdvanceDto.ViewAdvanceDto addAdvance(AdvanceDto.AddAdvanceDto dto, String recordedBy);

    /** Updates the customer name or amount on an existing advance record. */
    AdvanceDto.ViewAdvanceDto updateAdvance(UUID id, AdvanceDto.UpdateAdvanceDto dto, String performedBy);

    /** Permanently deletes an advance record and logs the action in the audit trail. */
    void deleteAdvance(UUID id, String performedBy);

    /** Returns a flat list of all advances showing only customer name and amount — used for summary views. */
    List<AdvanceDto.AdvanceSummaryDto> getAllAdvancesSummary();

    /** Returns a paginated list of all advances ordered by creation date descending. */
    Page<AdvanceDto.ViewAdvanceDto> getAllAdvances(PageDto pageDto);

    /** Returns a paginated list of advances whose customer name partially matches the given value. */
    Page<AdvanceDto.ViewAdvanceDto> searchByCustomer(String customerName, PageDto pageDto);

    /** Returns a paginated audit trail of all advance actions ordered by date descending. */
    Page<AuditTrailDto> getAdvanceAuditTrail(PageDto pageDto);

}
