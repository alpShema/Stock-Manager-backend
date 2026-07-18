package com.example.dalyda_backend_stockmanager.dtos;

import com.example.dalyda_backend_stockmanager.entities.Currency;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** DTOs for the Advance endpoints — create, update, summarize, and view customer advance records. */
public class AdvanceDto {

    /** Request body for recording a new customer advance. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddAdvanceDto {
        @NotBlank(message = "Customer name is required")
        private String customerName;

        @NotNull(message = "Currency is required")
        private Currency currency;

        private String saleCode;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;
    }

    /** Request body for updating an existing advance — all fields optional. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UpdateAdvanceDto {
        private String customerName;

        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;
    }

    /** Lightweight view showing only customer name and total advance amount — used in summary lists. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AdvanceSummaryDto {
        private String customerName;
        private BigDecimal amount;
    }

    /** Full advance record returned by GET endpoints. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewAdvanceDto {
        private UUID id;
        private String customerName;
        private Currency currency;
        private String saleCode;
        private BigDecimal amount;
        private LocalDate date;
        private String recordedBy;
        private LocalDateTime lastUpdatedAt;
        private String lastUpdatedBy;
    }
}
