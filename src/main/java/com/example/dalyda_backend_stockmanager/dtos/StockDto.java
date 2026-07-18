package com.example.dalyda_backend_stockmanager.dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** DTOs for the Stock endpoints — add, update, view, look up, and bulk-upload stock items. */
public class StockDto {

    /** Full stock record returned by GET endpoints. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewStockDto {
        private UUID id;
        private String code;
        private String name;
        private String containerName;
        private Integer quantity;
        private String weight;
        private BigDecimal price;
        private String recordedBy;
        private LocalDateTime createdAt;
        private String lastUpdatedBy;
        private LocalDateTime lastUpdatedAt;
    }

    /** Request body for creating a new stock item. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddStockDto {
        @NotBlank(message = "Item code is required")
        private String code;

        @NotBlank(message = "Item name is required")
        private String name;

        @NotBlank(message = "Container name is required")
        private String containerName;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        @NotNull(message = "Weight is required")
        private String weight;

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        private BigDecimal price;
    }

    /** Request body for updating a stock item — all fields optional. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UpdateStockDto {
        private String code;
        private String name;
        private String containerName;
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
        private String weight;
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        private BigDecimal price;
    }

    /** Minimal stock view returned by the item-lookup endpoint — used to verify a code exists before recording a sale. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class StockLookupDto {
        private String code;
        private String name;
        private String weight;
        private String message;
    }

    /** Response from the bulk CSV/Excel upload endpoint, listing successes, failures, and any row-level error messages. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class BulkUploadResponse {
        private int totalRows;
        private int successfulRows;
        private int failedRows;
        private List<String> errors;
        private List<ViewStockDto> addedItems;
    }
}
