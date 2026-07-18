package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.StockAuditDto;
import com.example.dalyda_backend_stockmanager.dtos.StockDto;
import com.example.dalyda_backend_stockmanager.entities.Stock;
import com.example.dalyda_backend_stockmanager.entities.StockAudit;
import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.mappers.SalesMapper;
import com.example.dalyda_backend_stockmanager.mappers.StockMapper;
import com.example.dalyda_backend_stockmanager.repositories.StockAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.StockRepository;
import com.example.dalyda_backend_stockmanager.services.StockService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Handles all business logic for stock management including add, update, delete, search, bulk upload, and auditing. */
@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

    private final StockRepository stockRepository;
    private final StockAuditRepository stockAuditRepository;
    private final PageServiceImpl pageServiceImpl;

    /** Returns the total count of distinct stock items in inventory. Returns 0 if inventory is empty. */
    @Override
    public Integer getTotalStock() {
        var stock = stockRepository.getTotalStock();
        return stock == null ? 0 : stock; // guard against null when inventory is empty
    }

    /** Returns the sum of price × quantity across all stock items. Returns ZERO if inventory is empty. */
    @Override
    public BigDecimal getTotalStockPrice() {
        var totalPrice = stockRepository.getTotalStockPrice();
        return totalPrice == null ? BigDecimal.ZERO : totalPrice; // guard against null when inventory is empty
    }

    /** Returns a paginated list of all stock items ordered by creation date descending. */
    @Override
    public Page<StockDto.ViewStockDto> viewAllStock(PageDto pageDto) {
        var pageable = pageServiceImpl.getPageable(pageDto); // convert PageDto to Spring Pageable
        var stockPage = stockRepository.findAllStock(pageable);
        return stockPage.map(StockMapper::toView); // convert each entity to the view DTO
    }

    /** Searches stock by keyword (partial match on code or name) and/or exact container name. Null/blank filters are ignored. */
    @Override
    public Page<StockDto.ViewStockDto> searchStock(String keyword, String containerName, PageDto pageDto) {
        var pageable = pageServiceImpl.getPageable(pageDto);
        String normalizedKeyword = normalizeFilter(keyword);     // trim and default to "" so the query treats it as "match all"
        String normalizedContainer = normalizeFilter(containerName);
        return stockRepository.searchStock(normalizedKeyword, normalizedContainer, pageable)
                .map(StockMapper::toView);
    }

    /** Returns all unique container names in the system, used to populate dropdowns in the UI. */
    @Override
    public List<String> getDistinctContainerNames() {
        return stockRepository.findDistinctContainerNames();
    }

    /** Returns all unique weight values in the system (e.g. KG_45, KG_75, BAGS), used to validate AddStockDto weight. */
    @Override
    public List<String> getDistinctWeights() {
        return stockRepository.findDistinctWeights();
    }

    /**
     * Looks up a stock item by code for the Add Sale form auto-fill.
     * Returns name and weight when exactly one match is found.
     * Returns a warning message when multiple items share the same code.
     */
    @Override
    public StockDto.StockLookupDto lookupByCode(String code) {
        List<Stock> matches = stockRepository.findAllByCode(code);
        if (matches.isEmpty()) {
            throw new ResourceNotFoundException("No stock item found with code: " + code);
        }
        if (matches.size() > 1) { // multiple items with the same code — warn the caller instead of guessing
            return new StockDto.StockLookupDto(code, null, null,
                    "There is more than one product with the same code");
        }
        var stock = matches.get(0);
        return new StockDto.StockLookupDto(stock.getCode(), stock.getName(), stock.getWeight(), null);
    }

    /** Adds a new stock item and logs the addition in the audit trail. */
    @Override
    @Transactional
    public StockDto.ViewStockDto addStock(StockDto.AddStockDto addStockDto, String recordedBy) {
        Stock stock = StockMapper.toEntity(addStockDto, recordedBy); // map DTO to entity
        Stock savedStock = stockRepository.save(stock);
        logAudit(savedStock.getId(), StockAuditAction.ADD, recordedBy,
                "Added stock item [code=" + savedStock.getCode() + ", name=" + savedStock.getName() + "]");
        return StockMapper.toView(savedStock);
    }

    /** Permanently deletes a stock item. Logs the deletion with full item details before removing. */
    @Override
    @Transactional
    public void deleteStock(UUID stockId, String deletedBy) {
        Stock stock = stockRepository.findById(stockId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock item with ID " + stockId + " not found"));
        // capture details before deletion so the audit log is meaningful even after the record is gone
        String details = "Deleted stock item [code=" + stock.getCode() +
                ", name=" + stock.getName() +
                ", quantity=" + stock.getQuantity() +
                ", price=" + stock.getPrice() + "]";
        logAudit(stockId, StockAuditAction.DELETE, deletedBy, details);
        stockRepository.delete(stock);
    }

    /**
     * Updates one or more fields of a stock item. Only non-null fields are changed (partial update).
     * The audit log records every changed field in the format: 'field: oldValue → newValue'.
     */
    @Override
    @Transactional
    public StockDto.ViewStockDto updateStock(UUID stockId, StockDto.UpdateStockDto updateStockDto, String updatedBy) {
        Stock stock = stockRepository.findById(stockId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock item with ID " + stockId + " not found"));
        String details = StockMapper.applyUpdate(stock, updateStockDto, updatedBy); // applies changes and returns a diff string for the audit log
        Stock updatedStock = stockRepository.save(stock);
        logAudit(stockId, StockAuditAction.UPDATE, updatedBy, details);
        return StockMapper.toView(updatedStock);
    }

    /**
     * Parses an Excel (.xlsx) file and saves each valid row as a stock item.
     * Each row is processed independently — errors on one row do not stop other rows from being saved.
     * Returns a summary of total, successful, and failed rows along with per-row error messages.
     */
    @Override
    public StockDto.BulkUploadResponse bulkUploadFromExcel(MultipartFile file, String recordedBy) {
        List<String> errors = new ArrayList<>();
        List<StockDto.ViewStockDto> addedItems = new ArrayList<>();
        int totalRows = 0;
        int successfulRows = 0;
        int failedRows = 0;

        if (file.isEmpty()) { // reject empty files before trying to parse
            errors.add("File is empty. Please upload a valid Excel file with data.");
            return new StockDto.BulkUploadResponse(totalRows, successfulRows, failedRows, errors, addedItems);
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".xlsx")) { // only .xlsx is supported
            errors.add("Invalid file type. Only Excel files (.xlsx) are allowed. File uploaded: " +
                    (fileName != null ? fileName : "unknown"));
            return new StockDto.BulkUploadResponse(totalRows, successfulRows, failedRows, errors, addedItems);
        }

        long maxFileSize = 10 * 1024 * 1024; // 10 MB cap to prevent memory issues on large uploads
        if (file.getSize() > maxFileSize) {
            errors.add("File size exceeds maximum limit of 10MB. Please reduce file size and try again.");
            return new StockDto.BulkUploadResponse(totalRows, successfulRows, failedRows, errors, addedItems);
        }

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0); // always read the first sheet

            for (int i = 1; i <= sheet.getLastRowNum(); i++) { // start at 1 to skip the header row
                Row row = sheet.getRow(i);
                if (row == null) continue; // skip completely empty rows

                totalRows++;
                try {
                    // columns: Code(0), Name(1), Container Name(2), Quantity(3), Price(4), Weight(5)
                    String code = getCellValueAsString(row.getCell(0));
                    String name = getCellValueAsString(row.getCell(1));
                    String containerName = getCellValueAsString(row.getCell(2));
                    Integer quantity = getCellValueAsInteger(row.getCell(3));
                    BigDecimal price = getCellValueAsBigDecimal(row.getCell(4));
                    String weightStr = getCellValueAsString(row.getCell(5));

                    // validate required fields — each check adds an error message and skips the row
                    if (code == null || code.isBlank()) {
                        errors.add("Row " + (i + 1) + ": Item code is required"); failedRows++; continue;
                    }
                    if (name == null || name.isBlank()) {
                        errors.add("Row " + (i + 1) + ": Item name is required"); failedRows++; continue;
                    }
                    if (containerName == null || containerName.isBlank()) {
                        errors.add("Row " + (i + 1) + ": Container name is required"); failedRows++; continue;
                    }
                    if (quantity == null || quantity < 1) {
                        errors.add("Row " + (i + 1) + ": Quantity must be at least 1"); failedRows++; continue;
                    }
                    if (price == null || price.compareTo(BigDecimal.valueOf(0.01)) < 0) {
                        errors.add("Row " + (i + 1) + ": Price must be greater than 0"); failedRows++; continue;
                    }

                    Stock savedStock = stockRepository.save(
                            StockMapper.toBulkEntity(code, name, containerName, quantity, price, weightStr.trim(), recordedBy));
                    logAudit(savedStock.getId(), StockAuditAction.ADD, recordedBy,
                            "Added via bulk upload [file=" + fileName + ", row=" + (i + 1) + "]");
                    addedItems.add(StockMapper.toView(savedStock));
                    successfulRows++;

                } catch (Exception e) {
                    errors.add("Row " + (i + 1) + ": " + e.getMessage()); // catch per-row exceptions so other rows still process
                    failedRows++;
                }
            }
        } catch (IOException e) {
            errors.add("Failed to read Excel file: " + e.getMessage()); // file-level error — nothing was saved
        }

        return new StockDto.BulkUploadResponse(totalRows, successfulRows, failedRows, errors, addedItems);
    }

    /** Generates and returns a pre-formatted Excel template file for use with the bulk upload endpoint. */
    @Override
    public ResponseEntity<byte[]> downloadExcelTemplate() {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Stock Template");
            String[] headers = {"Code", "Name", "Container Name", "Quantity", "Price", "Weight"};
            Row headerRow = sheet.createRow(0); // row 0 is the header
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            Row exampleRow = sheet.createRow(1); // row 1 shows a sample entry so users know what format to use
            exampleRow.createCell(0).setCellValue("ITEM001");
            exampleRow.createCell(1).setCellValue("Example Item");
            exampleRow.createCell(2).setCellValue("Container Alpha");
            exampleRow.createCell(3).setCellValue(10);
            exampleRow.createCell(4).setCellValue(25.50);
            exampleRow.createCell(5).setCellValue("12kg");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            byte[] bytes = out.toByteArray();
            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            httpHeaders.setContentDispositionFormData("attachment", "stock_upload_template.xlsx"); // triggers file download in the browser
            return ResponseEntity.ok().headers(httpHeaders).body(bytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Excel template", e);
        }
    }

    /** Returns the full audit trail of all actions performed on any stock item. */
    @Override
    public Page<StockAuditDto> getStockAuditTrail(PageDto pageDto) {
        return stockAuditRepository.findAllByOrderByPerformedAtDesc(pageServiceImpl.getPageable(pageDto))
                .map(StockMapper::toAuditDto); // convert each audit entity to the stock audit DTO
    }

    /** Saves an audit entry recording who performed what action on which stock item and when. */
    private void logAudit(UUID stockId, StockAuditAction action, String performedBy, String details) {
        stockAuditRepository.save(StockMapper.toAuditEntity(stockId, action, performedBy, details));
    }

    /** Trims a filter string and returns empty string if blank — prevents null/empty from leaking into JPQL queries. */
    private String normalizeFilter(String value) {
        if (value == null) return "";
        return value.trim();
    }

    /** Reads an Excel cell as a String regardless of its underlying cell type. Returns null for blank/formula cells. */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue()); // cast to long to avoid trailing ".0"
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    /** Reads an Excel cell as an Integer. Returns null if the cell is blank or cannot be parsed. */
    private Integer getCellValueAsInteger(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case NUMERIC -> (int) cell.getNumericCellValue();
            case STRING -> {
                try { yield Integer.parseInt(cell.getStringCellValue().trim()); }
                catch (NumberFormatException e) { yield null; }
            }
            default -> null;
        };
    }

    /** Reads an Excel cell as a BigDecimal. Returns null if the cell is blank or cannot be parsed. */
    private BigDecimal getCellValueAsBigDecimal(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue());
            case STRING -> {
                try { yield new BigDecimal(cell.getStringCellValue().trim()); }
                catch (NumberFormatException e) { yield null; }
            }
            default -> null;
        };
    }
}
