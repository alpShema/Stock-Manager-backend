package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.SalesDto;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Defines all sales operations including recording sales, querying, exporting, and auditing. */
public interface SalesService {

    /** Returns the number of sales transactions recorded in the current week (last 7 days). */
    Integer getWeeklySales();

    /** Returns the total revenue from sales recorded in the current week. */
    BigDecimal getWeeklySalesValue();

    /** Returns the 5 most recently recorded sales, used for dashboard widgets. */
    List<SalesDto.RecentSaleResponse> getRecentSales();

    /** Returns the number of individual sale transactions recorded today. */
    Integer getTodaySalesCount();

    /** Returns the total revenue from sales recorded today. */
    BigDecimal getTodaySalesAmount();

    /**
     * Records a new sale. The unit price is copied automatically from the matching stock item.
     * Stock quantity is decremented. Throws if stock is insufficient.
     */
    SalesDto.ViewSaleDto addSale(SalesDto.AddSaleDto dto, String recordedBy);

    /**
     * Updates the quantity, date, or price of an existing sale.
     * Stock quantity is adjusted automatically to reflect the difference.
     */
    SalesDto.ViewSaleDto updateSale(UUID id, SalesDto.UpdateSaleDto dto, String performedBy);

    /**
     * Permanently deletes a sale record and restores the sold quantity back to stock.
     */
    void deleteSale(UUID id, String performedBy);

    /** Returns a paginated list of all sales ordered by date descending. */
    Page<SalesDto.ViewSaleDto> getAllSales(PageDto pageDto);

    /** Returns a paginated list of sales filtered by item name, container name, and/or date range. */
    Page<SalesDto.ViewSaleDto> searchSales(String name, String containerName, LocalDate startDate, LocalDate endDate, PageDto pageDto);

    /** Exports all sales within the given date range to an Excel (.xlsx) file for download. */
    ResponseEntity<byte[]> exportToExcel(LocalDate startDate, LocalDate endDate);

    /** Returns a paginated list of sale records for a given stock item code, ordered by date descending. */
    Page<SalesDto.ViewSaleDto> getByCode(String code, PageDto pageDto);

    /** Returns a paginated audit trail of all sales actions ordered by date descending. */
    Page<AuditTrailDto> getSalesAuditTrail(PageDto pageDto);

}
