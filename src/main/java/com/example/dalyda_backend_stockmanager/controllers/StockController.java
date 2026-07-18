package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.StockAuditDto;
import com.example.dalyda_backend_stockmanager.dtos.StockDto;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** REST controller for inventory — add, update, delete, search, bulk upload, and audit trail for stock items. */
@Tag(name = "Stock", description = "Inventory management")
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/stock")
@PreAuthorize("hasAnyAuthority('USER', 'ADMIN', 'SUPER_ADMIN')")
public class StockController {

    private final StockService stockService;

    /** Adds a new stock item to inventory. The weight must be one of the configured allowed values. */
    @Operation(summary = "Add stock item", description = "Add a single new stock item to the inventory.")
    @PostMapping("/add")
    public ResponseEntity<GenericResponse<StockDto.ViewStockDto>> addStock(
            @Valid @RequestBody StockDto.AddStockDto addStockDto, // validates the request body against AddStockDto constraints
            Authentication authentication) { // holds the currently authenticated user's details
        var newStock = stockService.addStock(addStockDto, authentication.getName()); // delegates creation to the service layer
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Stock item added successfully", newStock));
    }

    /** Downloads a pre-formatted .xlsx template to be filled in and uploaded via POST /bulk-upload. */
    @Operation(summary = "Download Excel upload template", description = "Downloads a pre-formatted `.xlsx` template. Fill in your stock data and upload it")
    @GetMapping("/template/download")
    public ResponseEntity<byte[]> downloadExcelTemplate() {
        return stockService.downloadExcelTemplate(); // delegates file generation to the service layer
    }

    /** Imports multiple stock items from an .xlsx file; each row is processed independently and errors are reported per-row. */
    @Operation(summary = "Bulk upload stock from Excel", description = "Upload multiple stock items at once using the Excel template")
    @PostMapping(value = "/bulk-upload", consumes = "multipart/form-data") // accepts multipart file uploads only
    public ResponseEntity<GenericResponse<StockDto.BulkUploadResponse>> bulkUploadStock(
            @RequestParam("file") MultipartFile file, // the uploaded .xlsx file from the request
            Authentication authentication) { // holds the currently authenticated user's details
        var uploadResult = stockService.bulkUploadFromExcel(file, authentication.getName()); // processes each row in the Excel file
        if (uploadResult.getTotalRows() == 0 && !uploadResult.getErrors().isEmpty()) { // if the file had no valid rows at all, return 400
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new GenericResponse<>(uploadResult.getErrors().get(0), uploadResult));
        }
        String message = String.format("Upload completed: %d total rows, %d successful, %d failed",
                uploadResult.getTotalRows(), uploadResult.getSuccessfulRows(), uploadResult.getFailedRows()); // builds a summary message
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>(message, uploadResult));
    }

    /** Returns all stock items */
    @Operation(summary = "All stock ", description = "Returns all available stock items")
    @GetMapping("/")
    public ResponseEntity<GenericResponse<Page<StockDto.ViewStockDto>>> viewAllStock(PageDto page) { // pagination params from query
        var viewAllStock = stockService.viewAllStock(page); // fetches paginated stock list from service
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("Available Stock", viewAllStock));
    }

    /** Searches stock by item code or name (partial match) and optionally filters by container name. */
    @Operation(summary = "Search stock", description = "Search stock by item code or name and optionally filter by container name. ")
    @GetMapping("/search")
    public ResponseEntity<GenericResponse<Page<StockDto.ViewStockDto>>> searchStock(
            @RequestParam(required = false) String keyword, // null if not provided — ignored in query
            @RequestParam(required = false) String containerName, // null if not provided — ignored in query
            PageDto page) { // pagination params from query
        var searchStock = stockService.searchStock(keyword, containerName, page); // delegates filtered search to service
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("Available Stock", searchStock));
    }

    /** Returns the total number of distinct stock items currently held in inventory. */
    @Operation(summary = "Total stock count", description = "Returns the total number of distinct stock items currently in inventory.")
    @GetMapping("/total")
    public ResponseEntity<GenericResponse<Integer>> totalStock() {
        var totalStock = stockService.getTotalStock(); // fetches total stock count from service
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("This is the total Stock Number", totalStock));
    }

    /** Returns the total value of all stock */
    @Operation(summary = "Total stock value", description = "Returns the value of the total stock")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can view stock value
    @GetMapping("/value")
    public ResponseEntity<GenericResponse<BigDecimal>> totalStockPrice() {
        var totalStockPrice = stockService.getTotalStockPrice(); // fetches total stock value from service
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("This is the total Stock Price", totalStockPrice));
    }

    /** Returns all unique container names in the system;  */
    @Operation(summary = "Distinct container names", description = "Returns all unique container names stored in the system.")
    @GetMapping("/container/names")
    public ResponseEntity<GenericResponse<List<String>>> getDistinctContainerNames() {
        var containerNames = stockService.getDistinctContainerNames(); // fetches all unique container names
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("Container Names:", containerNames));
    }

    /** Returns all unique weight values in use */
    @Operation(summary = "Distinct weight values", description = "Returns all unique weight values stored in stock. ")
    @GetMapping("/weights")
    public ResponseEntity<GenericResponse<List<String>>> getDistinctWeights() {
        var weights = stockService.getDistinctWeights(); // fetches all unique weight values
        return ResponseEntity.ok(new GenericResponse<>("Weights", weights));
    }

    /** Looks up an item by stock code and returns its name and weight; */
    @Operation(summary = "Lookup item by code", description = "Returns the item name and weight for a given stock code.")
    @GetMapping("/lookup/{code}")
    public ResponseEntity<GenericResponse<StockDto.StockLookupDto>> lookupByCode(
            @PathVariable String code) { // extracts the stock code from the URL path
        var lookup = stockService.lookupByCode(code); // fetches stock details for the given code
        return ResponseEntity.ok(new GenericResponse<>("Lookup result", lookup));
    }

    /** Updates one or more fields of an existing stock item. All fields are optional.  */
    @Operation(summary = "Update stock item", description = "Update one or more fields of an existing stock item.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can update stock
    @PutMapping("/update/{id}")
    public ResponseEntity<GenericResponse<StockDto.ViewStockDto>> updateStock(
            @PathVariable("id") UUID stockId, // extracts the stock UUID from the URL path
            @Valid @RequestBody StockDto.UpdateStockDto updateStockDto, // validates the update request body
            Authentication authentication) { // holds the currently authenticated user's details
        var updatedStock = stockService.updateStock(stockId, updateStockDto, authentication.getName()); // delegates update to service
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("Stock item updated successfully", updatedStock));
    }

    /** Permanently deletes a stock item by UUID.*/
    @Operation(summary = "Delete stock item", description = "Permanently deletes a stock item by its UUID.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can delete stock
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<GenericResponse<Void>> deleteStock(
            @PathVariable("id") UUID stockId, // extracts the stock UUID from the URL path
            Authentication authentication) { // holds the currently authenticated user's details
        stockService.deleteStock(stockId, authentication.getName());
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("Stock item deleted successfully", null));
    }

    /** Returns the audit of Stock, all actions that took place in stock */
    @Operation(summary = "Stock audit trail", description = "Returns the audit of Stock, all actions that took place in stock")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can view audit trails
    @GetMapping("/audit-trail")
    public ResponseEntity<GenericResponse<Page<StockAuditDto>>> getStockAuditTrail(PageDto page) { // pagination params from query
        var audits = stockService.getStockAuditTrail(page); // fetches full stock audit history
        return ResponseEntity.status(HttpStatus.OK).body(new GenericResponse<>("Stock audit trail fetched successfully", audits));
    }
}
