package com.example.dalyda_backend_stockmanager.mappers;

import com.example.dalyda_backend_stockmanager.dtos.AdvanceDto;
import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.entities.Advance;
import com.example.dalyda_backend_stockmanager.entities.AdvanceAudit;
import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

/** Utility class for converting between Advance entities and Advance DTOs. */
public class AdvanceMapper {

    private AdvanceMapper() {}

    /** Converts an Advance entity into a ViewAdvanceDto for returning in API responses. */
    public static AdvanceDto.ViewAdvanceDto toView(Advance a) {
        return new AdvanceDto.ViewAdvanceDto(
                a.getId(),
                a.getCustomerName(),
                a.getCurrency(),
                a.getSaleCode(),
                a.getAmount(),
                a.getDate(),
                a.getRecordedBy(),
                a.getLastUpdatedAt(),
                a.getLastUpdatedBy()
        );
    }

    /** Converts an Advance entity into an AdvanceSummaryDto showing only customer name and amount. */
    public static AdvanceDto.AdvanceSummaryDto toSummary(Advance a) {
        return new AdvanceDto.AdvanceSummaryDto(a.getCustomerName(), a.getAmount());
    }

    /** Converts an AdvanceAudit entity into an AuditTrailDto for returning in audit trail responses. */
    public static AuditTrailDto toAuditDto(AdvanceAudit a) {
        return new AuditTrailDto(a.getAction(), a.getPerformedBy(), a.getPerformedAt(), a.getDetails());
    }

    /** Applies non-null fields from UpdateAdvanceDto onto an existing Advance entity and stamps the updater. */
    public static void applyUpdate(Advance advance, AdvanceDto.UpdateAdvanceDto dto, String performedBy) {
        if (dto.getCustomerName() != null) advance.setCustomerName(dto.getCustomerName());
        if (dto.getAmount() != null) advance.setAmount(dto.getAmount());
        advance.setLastUpdatedBy(performedBy);
        advance.setLastUpdatedAt(LocalDateTime.now(ZoneId.systemDefault()));
    }

    /** Maps an AddAdvanceDto into a new Advance entity with today's date set by the server. */
    public static Advance toEntity(AdvanceDto.AddAdvanceDto dto, String recordedBy) {
        Advance advance = new Advance();
        advance.setCustomerName(dto.getCustomerName());
        advance.setCurrency(dto.getCurrency());
        advance.setSaleCode(dto.getSaleCode());
        advance.setAmount(dto.getAmount());
        advance.setDate(LocalDate.now(ZoneId.systemDefault()));
        advance.setRecordedBy(recordedBy);
        return advance;
    }

    /** Maps advance audit data into an AdvanceAudit entity ready to be persisted  records the advance ID, action type, performer, details, and timestamp. */
    public static AdvanceAudit toAuditEntity(UUID advanceId, StockAuditAction action, String performedBy, String details){
        AdvanceAudit advanceAudit = new AdvanceAudit();
        advanceAudit.setAdvanceId(advanceId);
        advanceAudit.setAction(action);
        advanceAudit.setPerformedBy(performedBy);
        advanceAudit.setDetails(details);
        advanceAudit.setPerformedAt(LocalDateTime.now(ZoneId.systemDefault()));
        return  advanceAudit;
    }
}
