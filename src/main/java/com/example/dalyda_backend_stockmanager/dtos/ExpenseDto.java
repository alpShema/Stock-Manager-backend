package com.example.dalyda_backend_stockmanager.dtos;

import com.example.dalyda_backend_stockmanager.entities.Currency;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DTOs for the Expense endpoints — record and view business expenses. */
public class ExpenseDto {

    /** Request body for recording a new expense. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddExpenseDto {
        @NotBlank(message = "Description is required")
        private String description;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;

        @NotNull(message = "Currency is required")
        private Currency currency;
    }

    /** Full expense record returned by GET endpoints. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewExpenseDto {
        private String description;
        private BigDecimal amount;
        private Currency currency;
        private String recordedBy;
        private LocalDateTime expenseDate;
    }
}
