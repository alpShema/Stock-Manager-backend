package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.ExpenseDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.TillTransactionDto;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.TillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** REST controller for the cash till transactions, bank transfers, currency conversions, expenses, and audit trails. */
@Tag(name = "Till", description = "Manage the cash till transactions, bank transfers, currency conversions, and expenses.")
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/till")
@PreAuthorize("hasAnyAuthority('USER','ADMIN', 'SUPER_ADMIN')")
public class TillController {

    private final TillService tillService;


    /** Returns the USD-only till balance as a single decimal value. */
    @Operation(summary = "Total USD in till", description = "Returns only the USD balance as a single decimal value.")
    @GetMapping("/balance/usd")
    public ResponseEntity<GenericResponse<BigDecimal>> getTotalUSD() {
        var totalUSD = tillService.getTotalUSD(); // fetches USD balance only
        return ResponseEntity.ok(new GenericResponse<>("Total USD", totalUSD));
    }

    /** Returns the Francs till balance as a single decimal value. */
    @Operation(summary = "Total Francs in till", description = "Returns only the Francs balance as a single decimal value.")
    @GetMapping("/balance/francs")
    public ResponseEntity<GenericResponse<BigDecimal>> getTotalFrancs() {
        var totalFrancs = tillService.getTotalFrancs(); // fetches Francs balance only
        return ResponseEntity.ok(new GenericResponse<>("Total Francs", totalFrancs));
    }

    /** Records a manual till transaction of any type. */
    @Operation(summary = "Record till transaction", description = "Record a manual till transaction.")
    @PostMapping("/add/transaction")
    public ResponseEntity<GenericResponse<TillTransactionDto.ViewTillTransactionDto>> recordTransaction(
            @Valid @RequestBody TillTransactionDto.AddTillTransactionDto addTillTransactionDto, // validates request body
            Authentication authentication) { // holds the currently authenticated user's details
        var transaction = tillService.recordTransaction(addTillTransactionDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Transaction recorded", transaction));
    }

    /** Records a cash-to-bank transfer; creates a TILL_TO_BANK debit entry and reduces the till balance. */
    @Operation(summary = "Transfer cash to bank", description = "Record a cash transfer from the till to a bank account.")
    @PostMapping("/till-to-bank")
    public ResponseEntity<GenericResponse<TillTransactionDto.ViewTillTransactionDto>> tillToBank(
            @Valid @RequestBody TillTransactionDto.TillToBankDto tillToBankDto, // validates request body
            Authentication authentication) { // holds the currently authenticated user's details
        var tillTransaction = tillService.tillToBank(tillToBankDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Till to bank recorded", tillTransaction));
    }

    /** Records a francs-to-USD currency conversion;  */
    @Operation(summary = "Record Francs → USD conversion", description = "Record a currency exchange from francs to USD.")
    @PostMapping("/conversion/francs-to-usd")
    public ResponseEntity<GenericResponse<TillTransactionDto.ViewTillTransactionDto>> recordConversion(
            @Valid @RequestBody TillTransactionDto.RecordConversionDto recordConversionDto, // validates request body
            Authentication authentication) { // holds the currently authenticated user's details
        var viewTillTransaction = tillService.recordConversion(recordConversionDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Conversion recorded", viewTillTransaction));
    }

    /** Records a USD-to-francs currency conversion; */
    @Operation(summary = "Record USD → Francs conversion", description = "Record a currency exchange from USD to francs.")
    @PostMapping("/conversion/usd-to-francs")
    public ResponseEntity<GenericResponse<TillTransactionDto.ViewTillTransactionDto>> usdToFrancs(
            @Valid @RequestBody TillTransactionDto.UsdToFrancsDto usdToFrancsDto, // validates request body
            Authentication authentication) { // holds the currently authenticated user's details
        var viewTillTransaction = tillService.usdToFrancs(usdToFrancsDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Conversion recorded", viewTillTransaction));
    }

    /** Returns all till transactions  */
    @Operation(summary = "All till transactions", description = "Returns all till transactions ")
    @GetMapping("/transactions")
    public ResponseEntity<GenericResponse<Page<TillTransactionDto.ViewTillTransactionDto>>> getAllTransactions(PageDto page) { // pagination params  number and size from query
        var allTransactions = tillService.getAllTransactions(page);
        return ResponseEntity.ok(new GenericResponse<>("Transactions", allTransactions));
    }

    /** Returns the 5 most recent till transactions */
    @Operation(summary = "Top 5 recent transactions", description = "Returns the 5 most recent till transactions.")
    @GetMapping("/transactions/top5")
    public ResponseEntity<GenericResponse<List<TillTransactionDto.ViewTillTransactionDto>>> getTop5Transactions() {
        var top5Transactions = tillService.getTop5Transactions(); // fetches the 5 latest transactions
        return ResponseEntity.ok(new GenericResponse<>("Top 5 transactions", top5Transactions));
    }

    /** Permanently deletes a till transaction; the till balance is recalculated automatically. */
    @Operation(summary = "Delete till transaction", description = "Permanently delete a till transaction record. The till balance is recalculated automatically.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    @DeleteMapping("/delete/transaction/{id}")
    public ResponseEntity<GenericResponse<String>> deleteTransaction(
            @PathVariable UUID id, // extracts the transaction UUID from the URL path
            Authentication authentication) { // holds the currently authenticated user's details
        tillService.deleteTransaction(id, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Transaction deleted", null));
    }

    /** Returns a paginated audit trail of all actions on till transaction records. */
    @Operation(summary = "Till transaction audit trail", description = "Returns a paginated audit trail of all actions on till transaction records.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can view audit trails
    @GetMapping("/audit-trail/transaction")
    public ResponseEntity<GenericResponse<Page<AuditTrailDto>>> getTillAuditTrail(PageDto page) { // pagination params from query
        var tillAuditTrail = tillService.getTillAuditTrail(page); // fetches full till audit history
        return ResponseEntity.ok(new GenericResponse<>("Till audit trail", tillAuditTrail));
    }

    /** Records a business expense and automatically creates a corresponding EXPENSE debit entry in the till. */
    @Operation(summary = "Add expense", description = "Record a business expense.")
    @PostMapping("/add/expense")
    public ResponseEntity<GenericResponse<ExpenseDto.ViewExpenseDto>> addExpense(
            @Valid @RequestBody ExpenseDto.AddExpenseDto expenseDto, // validates request body
            Authentication authentication) { // holds the currently authenticated user's details
        var expense = tillService.addExpense(expenseDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Expense added", expense));
    }

    /** Returns all expense records */
    @Operation(summary = "All expenses", description = "Returns all expense records ordered by date descending.")
    @GetMapping("/expenses")
    public ResponseEntity<GenericResponse<Page<ExpenseDto.ViewExpenseDto>>> getAllExpenses(PageDto page) { // pagination params
        var allExpenses = tillService.getAllExpenses(page); // fetches paginated expenses from service
        return ResponseEntity.ok(new GenericResponse<>("Expenses", allExpenses));
    }

    /** Returns the 5 most recent expenses */
    @Operation(summary = "Top 5 recent expenses", description = "Returns the 5 most recent expenses.")
    @GetMapping("/expenses/top5")
    public ResponseEntity<GenericResponse<List<ExpenseDto.ViewExpenseDto>>> getTop5Expenses() {
        var top5Expense = tillService.getTop5Expenses(); // fetches the 5 latest expenses
        return ResponseEntity.ok(new GenericResponse<>("Top 5 expenses", top5Expense));
    }

    /** Permanently deletes an expense record. */
    @Operation(summary = "Delete expense", description = "Permanently delete an expense record.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
    @DeleteMapping("/delete/expense/{id}")
    public ResponseEntity<GenericResponse<String>> deleteExpense(
            @PathVariable UUID id, // extracts the expense UUID from the URL path
            Authentication authentication) { // holds the currently authenticated user's details
        tillService.deleteExpense(id, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Expense deleted", null));
    }

    /** Returns a paginated audit trail of all actions on expense records. */
    @Operation(summary = "Expense audit trail", description = "Returns a paginated audit trail of all actions on expense records.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can view audit trails
    @GetMapping("/audit-trail/expense")
    public ResponseEntity<GenericResponse<Page<AuditTrailDto>>> getExpenseAuditTrail(PageDto page) { // pagination params from query
        var expenseAuditTrail = tillService.getExpenseAuditTrail(page); // fetches full expense audit history
        return ResponseEntity.ok(new GenericResponse<>("Expense audit trail", expenseAuditTrail));
    }
}
