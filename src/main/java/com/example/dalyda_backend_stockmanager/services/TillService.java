package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.ExpenseDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.TillTransactionDto;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Defines all till management operations including transactions, bank transfers, currency conversions, and expenses. */
public interface TillService {


    /** Returns the current USD balance in the till, calculated from all inflows minus outflows. */
    BigDecimal getTotalUSD();

    /** Returns the current Francs balance in the till, calculated from all inflows minus outflows. */
    BigDecimal getTotalFrancs();

    /** Records a manual till transaction of any type (SALE_INCOME, EXPENSE, TILL_TO_BANK, FRANC_TO_USD_CONVERSION). */
    TillTransactionDto.ViewTillTransactionDto recordTransaction(TillTransactionDto.AddTillTransactionDto dto, String recordedBy);

    /** Records a cash transfer from the till to a bank account and debits the till balance accordingly. */
    TillTransactionDto.ViewTillTransactionDto tillToBank(TillTransactionDto.TillToBankDto dto, String recordedBy);

    /**
     * Records a Francs-to-USD currency conversion. Creates two ledger entries:
     * a Francs outflow and a USD inflow. USD received = francsAmount / exchangeRate.
     */
    TillTransactionDto.ViewTillTransactionDto recordConversion(TillTransactionDto.RecordConversionDto dto, String recordedBy);

    /** Permanently deletes a till transaction record. The balance is recalculated automatically on the next query. */
    void deleteTransaction(UUID id, String performedBy);

    /** Returns a paginated list of all till transactions ordered by date descending. */
    Page<TillTransactionDto.ViewTillTransactionDto> getAllTransactions(PageDto pageDto);

    /** Returns the 5 most recent till transactions, used for dashboard widgets. */
    List<TillTransactionDto.ViewTillTransactionDto> getTop5Transactions();

    /**
     * Records a business expense and automatically creates a corresponding EXPENSE debit entry in the till.
     */
    ExpenseDto.ViewExpenseDto addExpense(ExpenseDto.AddExpenseDto dto, String recordedBy);

    /** Permanently deletes an expense record. */
    void deleteExpense(UUID id, String performedBy);

    /** Returns a paginated list of all expenses ordered by date descending. */
    Page<ExpenseDto.ViewExpenseDto> getAllExpenses(PageDto pageDto);

    /** Returns the 5 most recent expenses, used for dashboard widgets. */
    List<ExpenseDto.ViewExpenseDto> getTop5Expenses();

    /** Returns a paginated audit trail of all till transaction actions ordered by date descending. */
    Page<AuditTrailDto> getTillAuditTrail(PageDto pageDto);

    /** Returns a paginated audit trail of all expense actions ordered by date descending. */
    Page<AuditTrailDto> getExpenseAuditTrail(PageDto pageDto);

    /**
     * Records a USD-to-francs currency conversion. Creates two ledger entries:
     * a USD outflow and a francs inflow. Francs received = usdAmount × exchangeRate.
     */
    TillTransactionDto.ViewTillTransactionDto usdToFrancs(TillTransactionDto.UsdToFrancsDto dto, String recordedBy);
}
