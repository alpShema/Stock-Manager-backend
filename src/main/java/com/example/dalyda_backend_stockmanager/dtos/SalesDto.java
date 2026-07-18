package com.example.dalyda_backend_stockmanager.dtos;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** DTOs for the Sales endpoints — record, update, and view sale transactions. */
public class SalesDto {

    /** Minimal sale summary used in dashboard recent-sales widgets. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RecentSaleResponse {
        private String code;
        private String name;
        private LocalDate date;
        private String containerName;
        private String recordedBy;
        private Integer quantity;
        private BigDecimal totalPrice;
    }

    /** Full sale record returned by GET endpoints. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewSaleDto {
        private UUID id;
        private LocalDate date;
        private String code;
        private String name;
        private Integer quantity;
        private BigDecimal price;
        private BigDecimal totalPrice;
        private String weight;
        private String containerName;
        private String recordedBy;
    }

    /** Request body for recording a new sale. Price is entered manually and must be at or above the stock item's minimum price. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddSaleDto {
        @NotBlank(message = "Item code is required")
        private String code;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        private BigDecimal price;

        @NotNull(message = "Date is required")
        private LocalDate date;
    }

    /** Request body for updating an existing sale — all fields optional. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UpdateSaleDto {
        private Integer quantity;
        private LocalDate date;

        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        private BigDecimal price;
    }
}
