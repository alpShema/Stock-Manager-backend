package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.SalesDto;
import com.example.dalyda_backend_stockmanager.entities.*;
import com.example.dalyda_backend_stockmanager.entities.Currency;
import com.example.dalyda_backend_stockmanager.exceptions.InsufficientStockException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.mappers.SalesMapper;
import com.example.dalyda_backend_stockmanager.repositories.*;
import com.example.dalyda_backend_stockmanager.services.SalesService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.util.*;

/** Handles all business logic for recording sales, adjusting stock, exporting data, and auditing. */
@Service
@RequiredArgsConstructor
public class SalesServiceImpl implements SalesService {

    private final SalesRepository salesRepository;
    private final SalesAuditRepository salesAuditRepository;
    private final StockRepository stockRepository;
    private final TillTransactionRepository tillTransactionRepository;
    private final PageServiceImpl pageService;

    /** Returns the number of sales transactions recorded in the past 7 days (today minus 6 days). */
    @Override
    public Integer getWeeklySales() {
        LocalDate end = LocalDate.now(ZoneId.systemDefault());
        LocalDate start = end.minusDays(6); // 7-day window ending today
        Long result = salesRepository.getWeeklySales(start, end);
        return result == null ? 0 : result.intValue(); // guard against null when no sales exist
    }

    /** Returns the total revenue from sales in the past 7 days. Returns ZERO if no sales exist. */
    @Override
    public BigDecimal getWeeklySalesValue() {
        LocalDate end = LocalDate.now(ZoneId.systemDefault());
        LocalDate start = end.minusDays(6); // 7-day window ending today
        BigDecimal result = salesRepository.getWeeklySalesValue(start, end);
        return result == null ? BigDecimal.ZERO : result; // guard against null when no sales exist
    }

    /** Returns the 5 most recently recorded sales for use in dashboard widgets. */
    @Override
    public List<SalesDto.RecentSaleResponse> getRecentSales() {
        return SalesMapper.map(salesRepository.findTop5ByOrderByDateDesc()); // maps list of entities to list of response DTOs
    }

    /** Returns the number of sales transactions recorded today (midnight to now). */
    @Override
    public Integer getTodaySalesCount() {
        Long result = salesRepository.getTodaySalesCount(LocalDate.now(ZoneId.systemDefault()));
        return result == null ? 0 : result.intValue(); // guard against null when no sales exist today
    }

    /** Returns the total revenue from sales recorded today. Returns ZERO if no sales exist. */
    @Override
    public BigDecimal getTodaySalesAmount() {
        BigDecimal result = salesRepository.getTodaySalesAmount(LocalDate.now(ZoneId.systemDefault()));
        return result == null ? BigDecimal.ZERO : result; // guard against null when no sales exist today
    }

    /**
     * Records a new sale and decrements the matching stock quantity.
     * Throws ResourceNotFoundException if the stock code does not exist.
     * Throws InsufficientStockException if available quantity is less than requested.
     * The entered price must be at or above the stock item's minimum price.
     */
    @Override
    @Transactional
    public SalesDto.ViewSaleDto addSale(SalesDto.AddSaleDto dto, String recordedBy) {
        Stock stock = stockRepository.findByCode(dto.getCode())
                .orElseThrow(() -> new ResourceNotFoundException("Stock item with code '" + dto.getCode() + "' not found"));

        if (stock.getQuantity() < dto.getQuantity()) { // reject if requested quantity exceeds available stock
            throw new InsufficientStockException("Insufficient stock for '" + stock.getName() + "'. Available: " + stock.getQuantity() + ", requested: " + dto.getQuantity());
        }

        if (dto.getPrice().compareTo(stock.getPrice()) < 0) { // reject if sale price is below the stock's minimum price floor
            throw new IllegalArgumentException("Sale price " + dto.getPrice() + " is below the minimum allowed price of " + stock.getPrice() + " for '" + stock.getName() + "'");
        }

        stock.setQuantity(stock.getQuantity() - dto.getQuantity()); // deduct sold units from stock
        stock.setLastUpdatedBy(recordedBy);
        stock.setLastUpdatedAt(LocalDateTime.now(ZoneId.systemDefault()));
        stockRepository.save(stock);

        Sales sale = SalesMapper.toEntity(dto, stock, recordedBy); // build the sale record from the dto + stock details
        salesRepository.save(sale);

        // record the revenue in the till as a SALE_INCOME transaction
        TillTransaction tillTx = new TillTransaction();
        tillTx.setType(TillTransactionType.SALE_INCOME);
        tillTx.setAmount(sale.getTotalPrice());
        tillTx.setCurrency(Currency.USD);
        tillTx.setDescription("Sale: " + dto.getQuantity() + " x " + stock.getName());
        tillTx.setSaleId(sale.getId()); // links this till entry to the sale so it can be reversed on deletion
        tillTx.setRecordedBy(recordedBy);
        tillTx.setTransactionDate(LocalDateTime.now(ZoneId.systemDefault()));
        tillTransactionRepository.save(tillTx);

        logAudit(sale.getId(), StockAuditAction.ADD, recordedBy,
                "Sale added: " + dto.getQuantity() + " units of " + stock.getName());

        return SalesMapper.toView(sale);
    }

    /**
     * Updates the quantity, date, or price of an existing sale.
     * When quantity changes, the stock difference is applied: extra quantity reduces stock, reduced quantity restores it.
     * Throws InsufficientStockException if the updated quantity would push stock negative.
     */
    @Override
    @Transactional
    public SalesDto.ViewSaleDto updateSale(UUID id, SalesDto.UpdateSaleDto dto, String performedBy) {
        Sales sale = salesRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found"));

        if (dto.getQuantity() != null && !dto.getQuantity().equals(sale.getQuantity())) {
            int diff = dto.getQuantity() - sale.getQuantity(); // positive diff = more units sold; negative = fewer
            Stock stock = stockRepository.findByCode(sale.getCode())
                    .orElseThrow(() -> new ResourceNotFoundException("Stock item not found for sale update"));
            int newStockQty = stock.getQuantity() - diff; // subtract the extra units (or restore if diff is negative)
            if (newStockQty < 0) { // guard: stock cannot go below zero
                throw new InsufficientStockException("Insufficient stock for update on '" + stock.getName() + "'. Available: " + stock.getQuantity() + ".");
            }
            stock.setQuantity(newStockQty);
            stock.setLastUpdatedBy(performedBy);
            stock.setLastUpdatedAt(LocalDateTime.now(ZoneId.systemDefault()));
            stockRepository.save(stock);
            sale.setQuantity(dto.getQuantity());
            sale.setTotalPrice(sale.getPrice().multiply(BigDecimal.valueOf(dto.getQuantity()))); // recalculate total after quantity change
        }

        SalesMapper.applyUpdate(sale, dto); // applies remaining non-null fields (date, price)
        salesRepository.save(sale);
        logAudit(sale.getId(), StockAuditAction.UPDATE, performedBy, "Sale updated");
        return SalesMapper.toView(sale);
    }

    /** Deletes a sale record and restores the sold quantity back to the matching stock item. */
    @Override
    @Transactional
    public void deleteSale(UUID id, String performedBy) {
        Sales sale = salesRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found"));

        stockRepository.findByCode(sale.getCode()).ifPresent(stock -> { // restore stock only if the item still exists
            stock.setQuantity(stock.getQuantity() + sale.getQuantity()); // return the sold units back to inventory
            stock.setLastUpdatedBy(performedBy);
            stock.setLastUpdatedAt(LocalDateTime.now(ZoneId.systemDefault()));
            stockRepository.save(stock);
        });

        // reverse the SALE_INCOME till entry that was created when this sale was recorded
        tillTransactionRepository.findBySaleId(sale.getId())
                .ifPresent(tillTransactionRepository::delete);

        logAudit(sale.getId(), StockAuditAction.DELETE, performedBy,
                "Sale deleted: " + sale.getQuantity() + " units of " + sale.getName() + " restored to stock");
        salesRepository.delete(sale);
    }

    /** Returns a paginated list of all sales ordered by date descending. */
    @Override
    public Page<SalesDto.ViewSaleDto> getAllSales(PageDto pageDto) {
        return salesRepository.findAllByOrderByDateDesc(pageService.getPageable(pageDto)).map(SalesMapper::toView);
    }

    /** Filters sales by item name, container name, and/or date range. All parameters are optional. */
    @Override
    public Page<SalesDto.ViewSaleDto> searchSales(String name, String containerName,
                                                   LocalDate startDate, LocalDate endDate,
                                                   PageDto pageDto) {
        Pageable pageable = pageService.getPageable(pageDto);
        LocalDate from = startDate != null ? startDate : LocalDate.of(2000, Month.JANUARY, 1); // fall back to a wide range if no start date
        LocalDate to = endDate != null ? endDate : LocalDate.of(2100, Month.DECEMBER, 31);   // fall back to a wide range if no end date
        String normalizedName = name != null ? name.trim() : "";
        String normalizedContainer = containerName != null ? containerName.trim() : "";
        return salesRepository.searchSales(normalizedName, normalizedContainer, from, to, pageable)
                .map(SalesMapper::toView);
    }

    /** Exports all sales within the given date range as an Excel (.xlsx) file download. Dates default to all-time if not provided. */
    @Override
    public ResponseEntity<byte[]> exportToExcel(LocalDate startDate, LocalDate endDate) {
        LocalDate from = startDate != null ? startDate : LocalDate.of(2000, 1, 1);
        LocalDate to = endDate != null ? endDate : LocalDate.now(ZoneId.systemDefault());
        List<Sales> sales = salesRepository.findByDateBetween(from, to);
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Sales");
            String[] headers = {"Date", "Code", "Name", "Container", "Weight", "Quantity", "Unit Price", "Total Price", "Recorded By"};
            Row headerRow = sheet.createRow(0); // row 0 is always the header
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            int rowIdx = 1; // data rows start at index 1
            for (Sales s : sales) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(s.getDate().toString());
                row.createCell(1).setCellValue(s.getCode());
                row.createCell(2).setCellValue(s.getName());
                row.createCell(3).setCellValue(s.getContainerName());
                row.createCell(4).setCellValue(s.getWeight() != null ? s.getWeight() : "");
                row.createCell(5).setCellValue(s.getQuantity());
                row.createCell(6).setCellValue(s.getPrice().doubleValue());
                row.createCell(7).setCellValue(s.getTotalPrice().doubleValue());
                row.createCell(8).setCellValue(s.getRecordedBy());
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            byte[] bytes = out.toByteArray();
            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            httpHeaders.setContentDispositionFormData("attachment", "sales_export.xlsx"); // triggers file download in the browser
            return ResponseEntity.ok().headers(httpHeaders).body(bytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Excel export", e);
        }
    }

    /** Returns a paginated list of sales for a given stock item code. Throws ResourceNotFoundException if no sales exist for that code. */
    @Override
    public Page<SalesDto.ViewSaleDto> getByCode(String code, PageDto pageDto) {
        Page<SalesDto.ViewSaleDto> result = salesRepository.findAllByCode(code, pageService.getPageable(pageDto))
                .map(SalesMapper::toView);
        if (result.isEmpty()) throw new ResourceNotFoundException("No sales found with code: " + code); // treat empty result as not found
        return result;
    }

    /** Returns a paginated audit trail of all actions performed on any sale record. */
    @Override
    public Page<AuditTrailDto> getSalesAuditTrail(PageDto pageDto) {
        return salesAuditRepository
                .findAllByOrderByPerformedAtDesc(pageService.getPageable(pageDto))
                .map(SalesMapper::toAuditDto); // convert each audit entity to the generic audit DTO
    }

    /** Saves an audit entry recording who performed what action on which sale and when. */
    private void logAudit(UUID salesId, StockAuditAction action, String performedBy, String details) {
        salesAuditRepository.save(SalesMapper.toAuditEntity(salesId, action, performedBy, details));
    }
}
