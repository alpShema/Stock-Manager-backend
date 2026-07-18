package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.SalesDto;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.SalesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** REST controller for sales — recording, searching, exporting, and auditing sales transactions. */
@Tag(name = "Sales", description = "Record and manage sales transactions.")
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/sales")
@PreAuthorize("hasAnyAuthority('USER', 'ADMIN', 'SUPER_ADMIN')")
public class SalesController {

    private final SalesService salesService;

    /** Records a new sale;  . */
    @Operation(summary = "Add sale", description = "Record a new sale. Enter the price manually — it must be at or above the stock's minimum price.")
    @PostMapping("/add")
    public ResponseEntity<GenericResponse<SalesDto.ViewSaleDto>> addSale(
            @Valid @RequestBody SalesDto.AddSaleDto dto, // validates the request body against AddSaleDto constraints
            Authentication authentication) { // holds the currently authenticated user's details
        var sale = salesService.addSale(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Sale added successfully", sale));
    }

    /** Returns all sales ordered by date descending. */
    @Operation(summary = "All sales", description = "Returns all recorded sales ordered by date descending.")
    @GetMapping("/")
    public ResponseEntity<GenericResponse<Page<SalesDto.ViewSaleDto>>> getAllSales(PageDto page) { // pagination params (page number and size) from query
        var allSales = salesService.getAllSales(page); // fetches paginated sales list from service
        return ResponseEntity.ok(new GenericResponse<>("Sales list", allSales));
    }

    /** Filters sales by item name, container name, and/or date range. All parameters are optional. */
    @Operation(summary = "Search sales", description = "Filter by item name, container name, and/or date range. All parameters optional. Dates: `YYYY-MM-DD`.")
    @GetMapping("/search")
    public ResponseEntity<GenericResponse<Page<SalesDto.ViewSaleDto>>> searchSales(
            @RequestParam(required = false) String name, // null if not provided  ignored in query
            @RequestParam(required = false) String containerName, // null if not provided  ignored in query
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate, // parses date string from query param
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate, // parses date string from query param
            PageDto page) { // pagination params page number and size from query
        var searchSales = salesService.searchSales(name, containerName, startDate, endDate, page);
        return ResponseEntity.ok(new GenericResponse<>("Search results", searchSales));
    }

    /** Returns the number of individual sale transactions recorded today. */
    @Operation(summary = "Today's sale count", description = "Number of individual sale transactions recorded today.")
    @GetMapping("/today/count")
    public ResponseEntity<GenericResponse<Integer>> todaySalesCount() {
        var salesCount = salesService.getTodaySalesCount(); // fetches today's transaction count from service
        return ResponseEntity.ok(new GenericResponse<>("Today Sales Count", salesCount));
    }

    /** Returns the total revenue from all sales recorded today. */
    @Operation(summary = "Today's sales amount", description = "Total revenue from sales recorded today.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can view revenue figures
    @GetMapping("/today/amount")
    public ResponseEntity<GenericResponse<BigDecimal>> todaySalesAmount() {
        var salesCounts = salesService.getTodaySalesAmount(); // fetches today's total revenue from service
        return ResponseEntity.ok(new GenericResponse<>("Today Sales Amount", salesCounts));
    }

    /** Returns the number of sales transactions recorded in the current week. */
    @Operation(summary = "Weekly sales count", description = "Number of sales transactions recorded in the current week.")
    @GetMapping("/total")
    public ResponseEntity<GenericResponse<Integer>> weeklySales() {
        var weeklyTransaction = salesService.getWeeklySales(); // fetches this week's transaction count from service
        return ResponseEntity.ok(new GenericResponse<>("Weekly Sales Count", weeklyTransaction));
    }

    /** Returns the total revenue from all sales in the current week. */
    @Operation(summary = "Weekly sales value", description = "Total revenue from sales in the current week.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can view revenue figures
    @GetMapping("/value")
    public ResponseEntity<GenericResponse<BigDecimal>> weeklySalesValue() {
        var weeklySalesValue = salesService.getWeeklySalesValue(); // fetches this week's total revenue from service
        return ResponseEntity.ok(new GenericResponse<>("Weekly Sales Value", weeklySalesValue));
    }

    /** Returns the 5 most recently recorded sales */
    @Operation(summary = "Recent sales (top 5)", description = "Returns the 5 most recently recorded sales.")
    @GetMapping("/recent")
    public ResponseEntity<GenericResponse<List<SalesDto.RecentSaleResponse>>> getRecentSales() {
        var recentSales = salesService.getRecentSales(); // fetches the 5 latest sales from service
        return ResponseEntity.ok(new GenericResponse<>("Recent Sales", recentSales));
    }

    /** Returns a paginated list of sale records for a given stock item code, ordered by date descending. */
    @Operation(summary = "Sales by item code", description = "Returns all sale records for a given stock item code, paginated and ordered by date descending.")
    @GetMapping("/code/{code}")
    public ResponseEntity<GenericResponse<Page<SalesDto.ViewSaleDto>>> getByCode(
            @PathVariable String code, // extracts the stock code from the URL path
            PageDto page) { // pagination params from query
        var itemCode = salesService.getByCode(code, page); // fetches paginated sales matching the given code
        return ResponseEntity.ok(new GenericResponse<>("Sales found", itemCode));
    }

    /** Downloads a .xlsx report containing all sales within the specified date range. */
    @Operation(summary = "Export sales to Excel", description = "Downloads a `.xlsx` report of all sales within the given date range.")
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportSales(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return salesService.exportToExcel(startDate, endDate);
    }

    /** Updates the quantity or date of a sale; stock is adjusted automatically. */
    @Operation(summary = "Update sale", description = "Update the quantity or date of an existing sale. All fields optional.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<GenericResponse<SalesDto.ViewSaleDto>> updateSale(
            @PathVariable UUID id, // extracts the sale UUID from the URL path
            @Valid @RequestBody SalesDto.UpdateSaleDto updateSaleDto, // validates the update request body
            Authentication authentication) { // holds the currently authenticated user's details
        var sale = salesService.updateSale(id, updateSaleDto, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Sale updated successfully", sale));
    }

    /** Deletes a sale record and restores the sold quantity back to stock. */
    @Operation(summary = "Delete sale", description = "Delete a sale record. The sold quantity is automatically restored to stock.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<GenericResponse<String>> deleteSale(
            @PathVariable UUID id, // extracts the sale UUID from the URL path
            Authentication authentication) { // holds the currently authenticated user's details
        salesService.deleteSale(id, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Sale deleted and stock restored", null));
    }

    /** Returns a paginated audit trail of all actions on sale records.  */
    @Operation(summary = "Sales audit trail", description = "Returns a paginated audit trail of all actions on sale records.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can view audit trails
    @GetMapping("/audit-trail")
    public ResponseEntity<GenericResponse<Page<AuditTrailDto>>> getSalesAuditTrail(PageDto page) { // pagination params from query
        var salesAuditTrail = salesService.getSalesAuditTrail(page); // fetches full sales audit history
        return ResponseEntity.ok(new GenericResponse<>("Sales audit trail", salesAuditTrail));
    }
}
