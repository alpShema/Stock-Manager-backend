package com.example.dalyda_backend_stockmanager.mappers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.ExpenseDto;
import com.example.dalyda_backend_stockmanager.dtos.TillTransactionDto;
import com.example.dalyda_backend_stockmanager.entities.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Utility class for converting between Till/Expense entities and their DTOs. */
public class TillMapper {

    private TillMapper() {}

    /** Converts a TillTransaction entity into a ViewTillTransactionDto for returning in API responses. */
    public static TillTransactionDto.ViewTillTransactionDto toView(TillTransaction tx) {
        return new TillTransactionDto.ViewTillTransactionDto(
                tx.getId(), tx.getType(), tx.getAmount(), tx.getCurrency(),
                tx.getDescription(), tx.getRecordedBy(), tx.getTransactionDate()
        );
    }

    /** Converts an Expense entity into a ViewExpenseDto for returning in API responses. */
    public static ExpenseDto.ViewExpenseDto toExpenseView(Expense e) {
        return new ExpenseDto.ViewExpenseDto(
                e.getDescription(), e.getAmount(), e.getCurrency(),
                e.getRecordedBy(), e.getExpenseDate()
        );
    }

    /** Converts a TillTransactionAudit entity into an AuditTrailDto for returning in audit trail responses. */
    public static AuditTrailDto toAuditDto(TillTransactionAudit a) {
        return new AuditTrailDto(a.getAction(), a.getPerformedBy(), a.getPerformedAt(), a.getDetails());
    }

    /** Converts an ExpenseAudit entity into an AuditTrailDto for returning in audit trail responses. */
    public static AuditTrailDto toExpenseAuditDto(ExpenseAudit a) {
        return new AuditTrailDto(a.getAction(), a.getPerformedBy(), a.getPerformedAt(), a.getDetails());
    }

    /** Maps an AddTillTransactionDto into a new TillTransaction entity with the type, amount, currency, description, and recorder set. */
    public static TillTransaction toEntity(TillTransactionDto.AddTillTransactionDto dto, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(dto.getType());
        tx.setAmount(dto.getAmount());
        tx.setCurrency(dto.getCurrency());
        tx.setDescription(dto.getDescription());
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps a TillToBankDto into a new TILL_TO_BANK TillTransaction entity. Falls back to a default description if none is provided. */
    public static TillTransaction toTillToBankEntity(TillTransactionDto.TillToBankDto dto, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(TillTransactionType.TILL_TO_BANK);
        tx.setAmount(dto.getAmount());
        tx.setCurrency(dto.getCurrency());
        tx.setDescription(dto.getDescription() != null ? dto.getDescription() : "Till to bank transfer");
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps the Francs outflow side of a Francs-to-USD conversion into a FRANC_TO_USD_CONVERSION TillTransaction entity. */
    public static TillTransaction toFrancsConversionEntity(BigDecimal francsAmount, String desc, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(TillTransactionType.FRANC_TO_USD_CONVERSION);
        tx.setAmount(francsAmount);
        tx.setCurrency(Currency.FRANCS);
        tx.setDescription(desc);
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps the USD inflow side of a currency conversion into a FRANC_TO_USD_CONVERSION TillTransaction entity. */
    public static TillTransaction toUsdConversionEntity(BigDecimal usdAmount, String desc, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(TillTransactionType.FRANC_TO_USD_CONVERSION);
        tx.setAmount(usdAmount);
        tx.setCurrency(Currency.USD);
        tx.setDescription(desc);
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps the USD outflow side of a USD-to-francs conversion into a USD_TO_FRANC_CONVERSION TillTransaction entity. */
    public static TillTransaction toUsdToFrancsOutEntity(BigDecimal usdAmount, String desc, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(TillTransactionType.USD_TO_FRANC_CONVERSION);
        tx.setAmount(usdAmount);
        tx.setCurrency(Currency.USD);
        tx.setDescription(desc);
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps the francs inflow side of a USD-to-francs conversion into a USD_TO_FRANC_CONVERSION TillTransaction entity. */
    public static TillTransaction toFrancsFromUsdInEntity(BigDecimal francsAmount, String desc, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(TillTransactionType.USD_TO_FRANC_CONVERSION);
        tx.setAmount(francsAmount);
        tx.setCurrency(Currency.FRANCS);
        tx.setDescription(desc);
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps an AddExpenseDto into a new Expense entity with description, amount, currency, and recorder set. */
    public static Expense toExpenseEntity(ExpenseDto.AddExpenseDto dto, String recordedBy) {
        Expense expense = new Expense();
        expense.setDescription(dto.getDescription());
        expense.setAmount(dto.getAmount());
        expense.setCurrency(dto.getCurrency());
        expense.setRecordedBy(recordedBy);
        return expense;
    }

    /** Maps an AddExpenseDto into a corresponding EXPENSE TillTransaction entity for the till ledger. */
    public static TillTransaction toExpenseTxEntity(ExpenseDto.AddExpenseDto dto, String recordedBy) {
        TillTransaction tx = new TillTransaction();
        tx.setType(TillTransactionType.EXPENSE);
        tx.setAmount(dto.getAmount());
        tx.setCurrency(dto.getCurrency());
        tx.setDescription(dto.getDescription());
        tx.setRecordedBy(recordedBy);
        return tx;
    }

    /** Maps till transaction audit data into a TillTransactionAudit entity ready to be persisted — records the transaction ID, action type, performer, and details. */
    public static TillTransactionAudit toTxAuditEntity(UUID transactionId, StockAuditAction action, String performedBy, String details) {
        TillTransactionAudit audit = new TillTransactionAudit();
        audit.setTransactionId(transactionId);
        audit.setAction(action);
        audit.setPerformedBy(performedBy);
        audit.setDetails(details);
        return audit;
    }

    /** Maps expense audit data into an ExpenseAudit entity ready to be persisted — records the expense ID, action type, performer, and details. */
    public static ExpenseAudit toExpenseAuditEntity(UUID expenseId, StockAuditAction action, String performedBy, String details) {
        ExpenseAudit audit = new ExpenseAudit();
        audit.setExpenseId(expenseId);
        audit.setAction(action);
        audit.setPerformedBy(performedBy);
        audit.setDetails(details);
        audit.setPerformedAt(LocalDateTime.now());
        return audit;
    }
}
