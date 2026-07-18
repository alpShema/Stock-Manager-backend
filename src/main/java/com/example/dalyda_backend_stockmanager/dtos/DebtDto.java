package com.example.dalyda_backend_stockmanager.dtos;

import com.example.dalyda_backend_stockmanager.entities.Currency;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** DTOs for the Debt endpoints — create, update, pay, and view customer debt records. */
public class DebtDto {

    /** Request body for recording a new customer debt. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddDebtDto {
        @NotBlank(message = "Customer name is required")
        private String customerName;

        private String itemName;

        @NotNull(message = "Currency is required")
        private Currency currency;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;
    }

    /** Request body for updating an existing debt — all fields optional. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UpdateDebtDto {
        private String customerName;

        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;
    }

    /** Request body for recording a partial or full payment against a debt. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PayDebtDto {
        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment must be greater than 0")
        private BigDecimal amountPaid;
    }

    /** Full debt record returned by GET endpoints. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewDebtDto {
        private UUID id;
        private String customerName;
        private String itemName;
        private Currency currency;
        private BigDecimal amount;
        private String status;
        private LocalDate date;
        private String recordedBy;
        private LocalDateTime lastUpdatedAt;
        private String lastUpdatedBy;
    }
}
