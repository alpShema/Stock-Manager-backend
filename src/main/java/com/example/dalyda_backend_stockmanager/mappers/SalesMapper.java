package com.example.dalyda_backend_stockmanager.mappers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.SalesDto;
import com.example.dalyda_backend_stockmanager.entities.Sales;
import com.example.dalyda_backend_stockmanager.entities.SalesAudit;
import com.example.dalyda_backend_stockmanager.entities.Stock;
import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Utility class for converting between Sales entities and Sales DTOs. */
public class SalesMapper {

    private SalesMapper() {}

    /** Converts a Sales entity into a RecentSaleResponse used in the recent sales dashboard widget. */
    public static SalesDto.RecentSaleResponse map(Sales sale) {
        return new SalesDto.RecentSaleResponse(
                sale.getCode(), sale.getName(), sale.getDate(),
                sale.getContainerName(), sale.getRecordedBy(),
                sale.getQuantity(), sale.getTotalPrice());
    }

    /** Converts a list of Sales entities into a list of RecentSaleResponse DTOs. */
    public static List<SalesDto.RecentSaleResponse> map(List<Sales> sales) {
        return sales.stream().map(SalesMapper::map).toList();
    }

    /** Converts a Sales entity into a ViewSaleDto for returning in API responses. */
    public static SalesDto.ViewSaleDto toView(Sales sale) {
        return new SalesDto.ViewSaleDto(
                sale.getId(), sale.getDate(), sale.getCode(), sale.getName(),
                sale.getQuantity(), sale.getPrice(), sale.getTotalPrice(),
                sale.getWeight(), sale.getContainerName(), sale.getRecordedBy());
    }

    /** Maps an AddSaleDto and the matched Stock into a new Sales entity; date defaults to today if not provided by the caller. */
    public static Sales toEntity(SalesDto.AddSaleDto dto, Stock stock, String recordedBy) {
        Sales sale = new Sales();
        sale.setCode(stock.getCode());
        sale.setName(stock.getName());
        sale.setContainerName(stock.getContainerName());
        sale.setWeight(stock.getWeight());
        sale.setPrice(dto.getPrice());
        sale.setQuantity(dto.getQuantity());
        sale.setTotalPrice(dto.getPrice().multiply(BigDecimal.valueOf(dto.getQuantity())));
        sale.setDate(dto.getDate() != null ? dto.getDate() : LocalDate.now());
        sale.setRecordedBy(recordedBy);
        return sale;
    }

    /** Applies non-null date and price fields from UpdateSaleDto onto an existing Sales entity; recalculates totalPrice when price changes. */
    public static void applyUpdate(Sales sale, SalesDto.UpdateSaleDto dto) {
        if (dto.getDate() != null) sale.setDate(dto.getDate());
        if (dto.getPrice() != null) {
            sale.setPrice(dto.getPrice());
            sale.setTotalPrice(dto.getPrice().multiply(BigDecimal.valueOf(sale.getQuantity())));
        }
    }

    /** Converts a SalesAudit entity into an AuditTrailDto for returning in audit trail responses. */
    public static AuditTrailDto toAuditDto(SalesAudit a) {
        return new AuditTrailDto(a.getAction(), a.getPerformedBy(), a.getPerformedAt(), a.getDetails());
    }

    /** Creates an SalesAudit record to be saved in the audit trail  captures who performed the action, what action it was, and any extra details. */
    public static SalesAudit toAuditEntity(UUID salesId, StockAuditAction action,String performedBy,String details){
       SalesAudit salesAudit = new SalesAudit();
       salesAudit.setSalesId(salesId);
       salesAudit.setAction(action);
       salesAudit.setPerformedBy(performedBy);
       salesAudit.setDetails(details);
       salesAudit.setPerformedAt(LocalDateTime.now());
       return salesAudit;
    }
}
