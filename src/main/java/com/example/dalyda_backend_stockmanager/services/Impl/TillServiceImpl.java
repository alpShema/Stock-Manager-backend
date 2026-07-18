package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.ExpenseDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.TillTransactionDto;
import com.example.dalyda_backend_stockmanager.entities.*;
import com.example.dalyda_backend_stockmanager.exceptions.BusinessException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.mappers.TillMapper;
import com.example.dalyda_backend_stockmanager.repositories.*;
import com.example.dalyda_backend_stockmanager.services.TillService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Handles all business logic for till transactions, bank transfers, currency conversions, and expenses. */
@Service
@RequiredArgsConstructor
public class TillServiceImpl implements TillService {

    private final TillTransactionRepository tillTransactionRepository;
    private final TillTransactionAuditRepository tillTransactionAuditRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseAuditRepository expenseAuditRepository;
    private final PageServiceImpl pageServiceImpl;

    /** Calculates the current USD balance: SALE_INCOME + FRANC_TO_USD_CONVERSION inflows minus EXPENSE + TILL_TO_BANK + USD_TO_FRANC_CONVERSION outflows. */
    @Override
    public BigDecimal getTotalUSD() {
        List<TillTransactionType> inTypes = List.of(TillTransactionType.SALE_INCOME, TillTransactionType.FRANC_TO_USD_CONVERSION); // sources that add USD
        List<TillTransactionType> outTypes = List.of(TillTransactionType.EXPENSE, TillTransactionType.TILL_TO_BANK, TillTransactionType.USD_TO_FRANC_CONVERSION); // uses that remove USD
        BigDecimal inflow = tillTransactionRepository.sumAmountByCurrencyAndTypeIn(Currency.USD, inTypes);
        BigDecimal outflow = tillTransactionRepository.sumAmountByCurrencyAndTypeOut(Currency.USD, outTypes);
        return inflow.subtract(outflow); // net USD balance
    }

    /** Calculates the current Francs balance: SALE_INCOME + USD_TO_FRANC_CONVERSION inflows minus EXPENSE + TILL_TO_BANK + FRANC_TO_USD_CONVERSION outflows. */
    @Override
    public BigDecimal getTotalFrancs() {
        List<TillTransactionType> inTypes = List.of(TillTransactionType.SALE_INCOME, TillTransactionType.USD_TO_FRANC_CONVERSION); // sources that add Francs
        List<TillTransactionType> outTypes = List.of(TillTransactionType.EXPENSE, TillTransactionType.TILL_TO_BANK, TillTransactionType.FRANC_TO_USD_CONVERSION); // uses that remove Francs
        BigDecimal inflow = tillTransactionRepository.sumAmountByCurrencyAndTypeIn(Currency.FRANCS, inTypes);
        BigDecimal outflow = tillTransactionRepository.sumAmountByCurrencyAndTypeOut(Currency.FRANCS, outTypes);
        return inflow.subtract(outflow); // net Francs balance
    }

    /** Throws BusinessException if deducting the given amount from the Francs balance would push it below zero. */
    private void checkFrancsBalance(BigDecimal amount) {
        BigDecimal current = getTotalFrancs();
        if (current.subtract(amount).compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(
                "Insufficient Francs balance. Available: " + current.toPlainString() + " Francs, required: " + amount.toPlainString() + " Francs.");
        }
    }

    /** Records a generic till transaction (type and currency provided by the caller). */
    @Override
    @Transactional
    public TillTransactionDto.ViewTillTransactionDto recordTransaction(TillTransactionDto.AddTillTransactionDto dto, String recordedBy) {
        boolean isFrancsOutflow = dto.getCurrency() == Currency.FRANCS &&
                List.of(TillTransactionType.EXPENSE, TillTransactionType.TILL_TO_BANK,
                        TillTransactionType.FRANC_TO_USD_CONVERSION).contains(dto.getType());
        if (isFrancsOutflow) checkFrancsBalance(dto.getAmount());
        TillTransaction tx = TillMapper.toEntity(dto, recordedBy); // map DTO to entity
        tillTransactionRepository.save(tx);
        logTxAudit(tx.getId(), StockAuditAction.ADD, recordedBy, "Transaction recorded: " + dto.getType());
        return TillMapper.toView(tx);
    }

    /** Records a TILL_TO_BANK debit transaction representing a cash transfer from the till to a bank account. */
    @Override
    @Transactional
    public TillTransactionDto.ViewTillTransactionDto tillToBank(TillTransactionDto.TillToBankDto dto, String recordedBy) {
        if (dto.getCurrency() == Currency.FRANCS) checkFrancsBalance(dto.getAmount());
        TillTransaction tx = TillMapper.toTillToBankEntity(dto, recordedBy); // builds a TILL_TO_BANK transaction entity
        tillTransactionRepository.save(tx);
        logTxAudit(tx.getId(), StockAuditAction.ADD, recordedBy, "Till to bank: " + dto.getAmount() + " " + dto.getCurrency());
        return TillMapper.toView(tx);
    }

    /**
     * Records a Francs → USD currency conversion. Creates two ledger entries: a Francs outflow and a USD inflow.
     * USD received = francsAmount ÷ exchangeRate (rounded half-up to 2 decimal places).
     * Returns the USD inflow transaction.
     */
    @Override
    @Transactional
    public TillTransactionDto.ViewTillTransactionDto recordConversion(TillTransactionDto.RecordConversionDto dto, String recordedBy) {
        checkFrancsBalance(dto.getFrancsAmount());
        BigDecimal usdAmount = dto.getFrancsAmount().divide(dto.getExchangeRate(), 2, java.math.RoundingMode.HALF_UP); // francs ÷ rate = USD
        String desc = dto.getDescription() != null ? dto.getDescription()
                : "Exchange: " + dto.getFrancsAmount().stripTrailingZeros().toPlainString() + " Francs → $" + usdAmount + " USD (rate: " + dto.getExchangeRate().stripTrailingZeros().toPlainString() + ")"; // auto-generate description if not provided

        TillTransaction francsOut = TillMapper.toFrancsConversionEntity(dto.getFrancsAmount(), desc, recordedBy); // debit Francs from till
        tillTransactionRepository.save(francsOut);

        TillTransaction usdIn = TillMapper.toUsdConversionEntity(usdAmount, desc, recordedBy); // credit USD into till
        tillTransactionRepository.save(usdIn);

        logTxAudit(usdIn.getId(), StockAuditAction.ADD, recordedBy,
                "Conversion: " + dto.getFrancsAmount() + " Francs at rate " + dto.getExchangeRate() + " -> " + usdAmount + " USD");
        return TillMapper.toView(usdIn); // return the USD inflow as the primary result
    }

    /**
     * Records a USD → Francs currency conversion. Creates two ledger entries: a USD outflow and a Francs inflow.
     * Francs received = usdAmount × exchangeRate.
     * Returns the Francs inflow transaction.
     */
    @Override
    @Transactional
    public TillTransactionDto.ViewTillTransactionDto usdToFrancs(TillTransactionDto.UsdToFrancsDto dto, String recordedBy) {
        BigDecimal francsAmount = dto.getUsdAmount().multiply(dto.getExchangeRate()); // USD × rate = Francs
        String desc = dto.getDescription() != null ? dto.getDescription()
                : "Exchange: $" + dto.getUsdAmount().stripTrailingZeros().toPlainString() + " USD → " + francsAmount.stripTrailingZeros().toPlainString() + " Francs (rate: " + dto.getExchangeRate().stripTrailingZeros().toPlainString() + ")"; // auto-generate description if not provided

        TillTransaction usdOut = TillMapper.toUsdToFrancsOutEntity(dto.getUsdAmount(), desc, recordedBy); // debit USD from till
        tillTransactionRepository.save(usdOut);

        TillTransaction francsIn = TillMapper.toFrancsFromUsdInEntity(francsAmount, desc, recordedBy); // credit Francs into till
        tillTransactionRepository.save(francsIn);

        logTxAudit(usdOut.getId(), StockAuditAction.ADD, recordedBy,
                "Conversion: " + dto.getUsdAmount() + " USD at rate " + dto.getExchangeRate() + " -> " + francsAmount + " Francs");
        return TillMapper.toView(francsIn); // return the Francs inflow as the primary result
    }

    /** Permanently deletes a till transaction after recording the deletion in the audit trail. */
    @Override
    @Transactional
    public void deleteTransaction(UUID id, String performedBy) {
        TillTransaction tx = tillTransactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        logTxAudit(id, StockAuditAction.DELETE, performedBy, "Transaction deleted"); // audit before delete
        tillTransactionRepository.delete(tx);
    }

    /** Returns a paginated list of all till transactions ordered by date descending. */
    @Override
    public Page<TillTransactionDto.ViewTillTransactionDto> getAllTransactions(PageDto pageDto) {
        return tillTransactionRepository
                .findAllByOrderByTransactionDateDesc(PageRequest.of(pageDto.getPage(), pageDto.getSize()))
                .map(TillMapper::toView); // convert each entity to the view DTO
    }

    /** Returns the 5 most recent till transactions for use in dashboard widgets. */
    @Override
    public List<TillTransactionDto.ViewTillTransactionDto> getTop5Transactions() {
        return tillTransactionRepository.findTop5ByOrderByTransactionDateDesc()
                .stream().map(TillMapper::toView).toList();
    }

    /**
     * Records a new expense and automatically creates a corresponding EXPENSE debit entry in the till.
     * Both the expense record and the till transaction are saved in the same transaction.
     */
    @Override
    @Transactional
    public ExpenseDto.ViewExpenseDto addExpense(ExpenseDto.AddExpenseDto dto, String recordedBy) {
        if (dto.getCurrency() == Currency.FRANCS) checkFrancsBalance(dto.getAmount());
        Expense expense = TillMapper.toExpenseEntity(dto, recordedBy); // map DTO to Expense entity
        expenseRepository.save(expense);

        TillTransaction tx = TillMapper.toExpenseTxEntity(dto, recordedBy); // create matching EXPENSE debit in the till
        tillTransactionRepository.save(tx);

        logExpenseAudit(expense.getId(), StockAuditAction.ADD, recordedBy, "Expense added: " + dto.getDescription());
        return TillMapper.toExpenseView(expense);
    }

    /** Permanently deletes an expense record after recording the deletion in the audit trail. */
    @Override
    @Transactional
    public void deleteExpense(UUID id, String performedBy) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        logExpenseAudit(id, StockAuditAction.DELETE, performedBy, "Expense deleted"); // audit before delete
        expenseRepository.delete(expense);
    }

    /** Returns a paginated list of all expenses ordered by date descending. */
    @Override
    public Page<ExpenseDto.ViewExpenseDto> getAllExpenses(PageDto pageDto) {
        return expenseRepository
                .findAllByOrderByExpenseDateDesc(PageRequest.of(pageDto.getPage(), pageDto.getSize()))
                .map(TillMapper::toExpenseView); // convert each entity to the view DTO
    }

    /** Returns the 5 most recent expenses for use in dashboard widgets. */
    @Override
    public List<ExpenseDto.ViewExpenseDto> getTop5Expenses() {
        return expenseRepository.findTop5ByOrderByExpenseDateDesc()
                .stream().map(TillMapper::toExpenseView).toList();
    }

    /** Returns a paginated audit trail of all actions performed on any till transaction. */
    @Override
    public Page<AuditTrailDto> getTillAuditTrail(PageDto pageDto) {
        return tillTransactionAuditRepository
                .findAllByOrderByPerformedAtDesc(pageServiceImpl.getPageable(pageDto))
                .map(TillMapper::toAuditDto); // convert each audit entity to the generic audit DTO
    }

    /** Returns a paginated audit trail of all actions performed on any expense record. */
    @Override
    public Page<AuditTrailDto> getExpenseAuditTrail(PageDto pageDto) {
        return expenseAuditRepository
                .findAllByOrderByPerformedAtDesc(pageServiceImpl.getPageable(pageDto))
                .map(TillMapper::toExpenseAuditDto); // convert each audit entity to the generic audit DTO
    }

    /** Saves an audit entry for a till transaction, recording who performed what action and when. */
    private void logTxAudit(UUID txId, StockAuditAction action, String performedBy, String details) {
        tillTransactionAuditRepository.save(TillMapper.toTxAuditEntity(txId, action, performedBy, details));
    }

    /** Saves an audit entry for an expense, recording who performed what action and when. */
    private void logExpenseAudit(UUID expenseId, StockAuditAction action, String performedBy, String details) {
        expenseAuditRepository.save(TillMapper.toExpenseAuditEntity(expenseId, action, performedBy, details));
    }
}
