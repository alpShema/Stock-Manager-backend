package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.StockAuditDto;
import com.example.dalyda_backend_stockmanager.dtos.StockDto;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Defines all inventory management operations including adding stock, searching, bulk upload, and auditing. */
public interface StockService {

    /** Returns the total number of distinct stock items currently in inventory. */
    Integer getTotalStock();

    /** Returns the total inventory value calculated as the sum of price × quantity across all items. */
    BigDecimal getTotalStockPrice();

    /** Returns a paginated list of all stock items ordered by creation date descending. */
    Page<StockDto.ViewStockDto> viewAllStock(PageDto pageDto);

    /** Returns a paginated list of stock items matching the keyword (code or name) and optional container name filter. */
    Page<StockDto.ViewStockDto> searchStock(String keyword, String containerName, PageDto pageDto);

    /** Returns all unique container names stored in stock — used to populate dropdowns in the UI. */
    List<String> getDistinctContainerNames();

    /** Returns all unique weight values stored in stock — used to validate the weight field on add/update. */
    List<String> getDistinctWeights();

    /**
     * Looks up a stock item by its code and returns the name and weight.
     * Used in the Add Sale form to auto-fill item details when a code is entered.
     */
    StockDto.StockLookupDto lookupByCode(String code);

    /** Adds a new stock item to the inventory and logs the action in the audit trail. */
    StockDto.ViewStockDto addStock(StockDto.AddStockDto addStockDto, String recordedBy);

    /** Permanently deletes a stock item and logs the action in the audit trail. */
    void deleteStock(UUID stockId, String deletedBy);

    /** Updates one or more fields of an existing stock item. Only provided fields are changed. */
    StockDto.ViewStockDto updateStock(UUID stockId, StockDto.UpdateStockDto updateStockDto, String updatedBy);

    /**
     * Processes an Excel (.xlsx) file and bulk-inserts stock items row by row.
     * Rows with errors are skipped and reported in the response — valid rows are saved immediately.
     */
    StockDto.BulkUploadResponse bulkUploadFromExcel(MultipartFile file, String recordedBy);

    /** Returns the full audit trail of all actions on any stock item, ordered newest first. */
    Page<StockAuditDto> getStockAuditTrail(PageDto pageDto);

    /** Generates and returns a pre-formatted Excel template for bulk stock upload. */
    ResponseEntity<byte[]> downloadExcelTemplate();
}
