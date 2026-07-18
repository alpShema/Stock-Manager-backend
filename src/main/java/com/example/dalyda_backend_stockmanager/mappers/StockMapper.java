package com.example.dalyda_backend_stockmanager.mappers;

import com.example.dalyda_backend_stockmanager.dtos.StockDto;
import com.example.dalyda_backend_stockmanager.dtos.StockAuditDto;
import com.example.dalyda_backend_stockmanager.entities.Stock;
import com.example.dalyda_backend_stockmanager.entities.StockAudit;
import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Utility class for converting between Stock entities and Stock DTOs. */
public class StockMapper {

    private StockMapper() {}

    /** Converts a Stock entity into a ViewStockDto for returning in API responses. */
    public static StockDto.ViewStockDto toView(Stock stock) {
        return new StockDto.ViewStockDto(
                stock.getId(),
                stock.getCode(),
                stock.getName(),
                stock.getContainerName(),
                stock.getQuantity(),
                stock.getWeight(),
                stock.getPrice(),
                stock.getRecordedBy(),
                stock.getCreatedAt(),
                stock.getLastUpdatedBy(),
                stock.getLastUpdatedAt()
        );
    }

    /** Maps an AddStockDto into a new Stock entity ready to be persisted. */
    public static Stock toEntity(StockDto.AddStockDto addStockDto, String recordedBy) {
        Stock stock = new Stock(addStockDto.getCode(), addStockDto.getName(), addStockDto.getContainerName(),
                addStockDto.getQuantity(), addStockDto.getWeight(), addStockDto.getPrice(), recordedBy);
        stock.setCreatedAt(LocalDateTime.now());
        return stock;
    }

    /** Maps individual field values from a bulk Excel upload into a new Stock entity with a pre-assigned UUID. */
    public static Stock toBulkEntity(String code, String name, String containerName,
                                     Integer quantity, BigDecimal price, String weight, String recordedBy) {
        Stock stock = new Stock();
        stock.setId(java.util.UUID.randomUUID());
        stock.setCode(code);
        stock.setName(name);
        stock.setContainerName(containerName);
        stock.setQuantity(quantity);
        stock.setPrice(price);
        stock.setWeight(weight);
        stock.setRecordedBy(recordedBy);
        stock.setCreatedAt(LocalDateTime.now());
        return stock;
    }

    /**
     * Applies non-null fields from UpdateStockDto onto an existing Stock entity, stamps the updater,
     * and returns a human-readable change summary in the format 'field: oldValue -> newValue'.
     */
    public static String applyUpdate(Stock stock, StockDto.UpdateStockDto dto, String updatedBy) {
        StringBuilder changes = new StringBuilder();
        if (dto.getCode() != null && !dto.getCode().isBlank()) {
            appendChange(changes, "code", stock.getCode(), dto.getCode());
            stock.setCode(dto.getCode());
        }
        if (dto.getName() != null && !dto.getName().isBlank()) {
            appendChange(changes, "name", stock.getName(), dto.getName());
            stock.setName(dto.getName());
        }
        if (dto.getContainerName() != null && !dto.getContainerName().isBlank()) {
            appendChange(changes, "containerName", stock.getContainerName(), dto.getContainerName());
            stock.setContainerName(dto.getContainerName());
        }
        if (dto.getQuantity() != null) {
            appendChange(changes, "quantity", stock.getQuantity(), dto.getQuantity());
            stock.setQuantity(dto.getQuantity());
        }
        if (dto.getWeight() != null) {
            appendChange(changes, "weight", stock.getWeight(), dto.getWeight());
            stock.setWeight(dto.getWeight());
        }
        if (dto.getPrice() != null) {
            appendChange(changes, "price", stock.getPrice(), dto.getPrice());
            stock.setPrice(dto.getPrice());
        }
        stock.setLastUpdatedBy(updatedBy);
        stock.setLastUpdatedAt(LocalDateTime.now());
        return changes.isEmpty() ? "Update called with no effective field change" : "Updated fields: " + changes;
    }

    private static void appendChange(StringBuilder changes, String field, Object oldValue, Object newValue) {
        if (String.valueOf(oldValue).equals(String.valueOf(newValue))) return; // skip unchanged fields
        if (!changes.isEmpty()) changes.append("; ");
        changes.append(field).append(": '").append(oldValue).append("' → '").append(newValue).append("'");
    }

    /** Converts a StockAudit entity into a StockAuditDto for returning in audit trail responses. */
    public static StockAuditDto toAuditDto(StockAudit a) {
        return new StockAuditDto(a.getId(), a.getStockId(), a.getAction(), a.getPerformedBy(), a.getPerformedAt(), a.getDetails());
    }

    /** Creates an StockAudit record to be saved in the audit trail  captures who performed the action, what action it was, and any extra details. */
    public static StockAudit toAuditEntity(UUID stockId, StockAuditAction action, String performedBy, String details){
        StockAudit stockAudit = new StockAudit();
        stockAudit.setStockId(stockId);
        stockAudit.setAction(action);
        stockAudit.setPerformedBy(performedBy);
        stockAudit.setDetails(details);
        stockAudit.setPerformedAt(LocalDateTime.now());
        return  stockAudit;
    }
}
