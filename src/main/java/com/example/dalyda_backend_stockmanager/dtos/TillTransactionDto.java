package com.example.dalyda_backend_stockmanager.dtos;

import com.example.dalyda_backend_stockmanager.entities.Currency;
import com.example.dalyda_backend_stockmanager.entities.TillTransactionType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
/** DTOs for till transaction operations — recording, viewing, converting, and checking balances. */
public class TillTransactionDto {

    /** Request body for manually recording a till transaction of any type. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddTillTransactionDto {
        @NotNull(message = "Transaction type is required")
        private TillTransactionType type;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;

        @NotNull(message = "Currency is required")
        private Currency currency;

        @Size(max = 255, message = "Description must not exceed 255 characters")
        private String description;
    }

    /** Request body for recording a Francs-to-USD currency conversion. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RecordConversionDto {
        @NotNull(message = "Francs amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal francsAmount;

        @NotNull(message = "Exchange rate is required")
        @DecimalMin(value = "0.01", message = "Exchange rate must be greater than 0")
        private BigDecimal exchangeRate;

        @Size(max = 255, message = "Description must not exceed 255 characters")
        private String description;
    }

    /** Request body for recording a cash transfer from the till to a bank account. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TillToBankDto {
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal amount;

        @NotNull(message = "Currency is required")
        private Currency currency;

        @Size(max = 255, message = "Description must not exceed 255 characters")
        private String description;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewTillTransactionDto {
        private UUID id;
        private TillTransactionType type;
        private BigDecimal amount;
        private Currency currency;
        private String description;
        private String recordedBy;
        private LocalDateTime transactionDate;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UsdToFrancsDto {
        @NotNull(message = "USD amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        private BigDecimal usdAmount;

        @NotNull(message = "Exchange rate is required")
        @DecimalMin(value = "0.01", message = "Exchange rate must be greater than 0")
        private BigDecimal exchangeRate;

        private String description;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TillBalanceDto {
        private BigDecimal totalUSD;
        private BigDecimal totalFrancs;
    }
}
