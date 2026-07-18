package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.ExpenseDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.TillTransactionDto;
import com.example.dalyda_backend_stockmanager.entities.Currency;
import com.example.dalyda_backend_stockmanager.entities.Expense;
import com.example.dalyda_backend_stockmanager.entities.TillTransaction;
import com.example.dalyda_backend_stockmanager.entities.TillTransactionType;
import com.example.dalyda_backend_stockmanager.repositories.ExpenseAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.ExpenseRepository;
import com.example.dalyda_backend_stockmanager.repositories.TillTransactionAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.TillTransactionRepository;
import com.example.dalyda_backend_stockmanager.services.Impl.TillServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

// Pure unit test — no Spring context, no HTTP layer, no database
@ExtendWith(MockitoExtension.class)
class TillServiceImplTest {

    // repository mocks — dependencies injected into the service under test
    @Mock TillTransactionRepository tillTransactionRepository;
    @Mock TillTransactionAuditRepository tillTransactionAuditRepository;
    @Mock ExpenseRepository expenseRepository;
    @Mock ExpenseAuditRepository expenseAuditRepository;

    @InjectMocks TillServiceImpl tillService; // Mockito injects the mocks above into this instance

    // builds a TillTransaction entity with the given type, amount, and currency for use in stubs
    private TillTransaction buildTx(TillTransactionType type, BigDecimal amount, Currency currency) {
        TillTransaction t = new TillTransaction();
        t.setId(UUID.randomUUID());
        t.setType(type); t.setAmount(amount); t.setCurrency(currency);
        t.setDescription("test"); t.setRecordedBy("admin@dalyda.com");
        t.setTransactionDate(LocalDateTime.now());
        return t;
    }

    // builds a fully-populated Expense entity for use in test stubs and assertions
    private Expense buildExpense() {
        Expense e = new Expense();
        e.setId(UUID.randomUUID());
        e.setDescription("Office supplies"); e.setAmount(BigDecimal.valueOf(45.00));
        e.setCurrency(Currency.USD); e.setRecordedBy("admin@dalyda.com");
        e.setExpenseDate(LocalDateTime.now());
        return e;
    }

    // getTotalUSD / getTotalFrancs — compute net balance as inflow minus outflow per currency

    @Test
    void getTotalUSD_returnsNetBalance() {
        given(tillTransactionRepository.sumAmountByCurrencyAndTypeIn(eq(Currency.USD), any()))
                .willReturn(BigDecimal.valueOf(1500.00)); // total USD received (sales income + franc conversions)
        given(tillTransactionRepository.sumAmountByCurrencyAndTypeOut(eq(Currency.USD), any()))
                .willReturn(BigDecimal.valueOf(250.00)); // total USD paid out (expenses + bank transfers + USD-to-franc conversions)

        assertThat(tillService.getTotalUSD()).isEqualByComparingTo(BigDecimal.valueOf(1250.00)); // 1500 - 250 = 1250 net balance
    }

    @Test
    void getTotalFrancs_returnsNetBalance() {
        given(tillTransactionRepository.sumAmountByCurrencyAndTypeIn(eq(Currency.FRANCS), any()))
                .willReturn(BigDecimal.valueOf(1000000.00)); // total francs received
        given(tillTransactionRepository.sumAmountByCurrencyAndTypeOut(eq(Currency.FRANCS), any()))
                .willReturn(BigDecimal.valueOf(150000.00)); // total francs paid out

        assertThat(tillService.getTotalFrancs()).isEqualByComparingTo(BigDecimal.valueOf(850000.00)); // 1000000 - 150000 = 850000 net balance
    }

    // recordTransaction — persists a single transaction entry and writes an audit record

    @Test
    void recordTransaction_savesAndReturnsViewDto() {
        TillTransactionDto.AddTillTransactionDto dto = new TillTransactionDto.AddTillTransactionDto();
        dto.setType(TillTransactionType.SALE_INCOME); // type determines whether this is an inflow or outflow in the balance calculation
        dto.setAmount(BigDecimal.valueOf(200.00));
        dto.setCurrency(Currency.USD);

        TillTransaction saved = buildTx(TillTransactionType.SALE_INCOME, BigDecimal.valueOf(200.00), Currency.USD);
        given(tillTransactionRepository.save(any(TillTransaction.class))).willReturn(saved);

        TillTransactionDto.ViewTillTransactionDto result =
                tillService.recordTransaction(dto, "admin@dalyda.com");

        assertThat(result).isNotNull();
        assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(result.getCurrency()).isEqualTo(Currency.USD); // currency is preserved on the saved transaction
        verify(tillTransactionAuditRepository).save(any()); // every write must produce an audit trail record
    }

    // tillToBank — records a cash transfer from the till to the bank

    @Test
    void tillToBank_savesAndReturnsViewDto() {
        TillTransactionDto.TillToBankDto dto = new TillTransactionDto.TillToBankDto();
        dto.setAmount(BigDecimal.valueOf(500.00));
        dto.setCurrency(Currency.USD);
        dto.setDescription("Weekly deposit"); // description is required to identify the purpose of the transfer

        TillTransaction saved = buildTx(TillTransactionType.TILL_TO_BANK, BigDecimal.valueOf(500.00), Currency.USD);
        given(tillTransactionRepository.save(any(TillTransaction.class))).willReturn(saved);

        TillTransactionDto.ViewTillTransactionDto result =
                tillService.tillToBank(dto, "admin@dalyda.com");

        assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(500.00));
        verify(tillTransactionAuditRepository).save(any());
    }

    // recordConversion (francs → USD) — saves two entries: francs outflow and USD inflow

    @Test
    void recordConversion_savesTwoTransactionsAndReturnsUsdEntry() {
        TillTransactionDto.RecordConversionDto dto = new TillTransactionDto.RecordConversionDto();
        dto.setFrancsAmount(BigDecimal.valueOf(280000.00));
        dto.setExchangeRate(BigDecimal.valueOf(2800.00)); // 280000 / 2800 = 100 USD

        TillTransaction usdTx = buildTx(
                TillTransactionType.FRANC_TO_USD_CONVERSION, BigDecimal.valueOf(100.00), Currency.USD);
        given(tillTransactionRepository.save(any(TillTransaction.class))).willReturn(usdTx);

        TillTransactionDto.ViewTillTransactionDto result =
                tillService.recordConversion(dto, "admin@dalyda.com");

        assertThat(result.getCurrency()).isEqualTo(Currency.USD); // response represents the USD inflow side of the conversion
        verify(tillTransactionRepository, org.mockito.Mockito.times(2)).save(any()); // two saves: one francs outflow, one USD inflow
    }

    // usdToFrancs — saves two entries: USD outflow and francs inflow

    @Test
    void usdToFrancs_savesTwoTransactionsAndReturnsFrancsEntry() {
        TillTransactionDto.UsdToFrancsDto dto = new TillTransactionDto.UsdToFrancsDto();
        dto.setUsdAmount(BigDecimal.valueOf(100.00));
        dto.setExchangeRate(BigDecimal.valueOf(2800.00)); // 100 * 2800 = 280000 francs

        TillTransaction francsTx = buildTx(
                TillTransactionType.USD_TO_FRANC_CONVERSION, BigDecimal.valueOf(280000.00), Currency.FRANCS);
        given(tillTransactionRepository.save(any(TillTransaction.class))).willReturn(francsTx);

        TillTransactionDto.ViewTillTransactionDto result =
                tillService.usdToFrancs(dto, "admin@dalyda.com");

        assertThat(result.getCurrency()).isEqualTo(Currency.FRANCS); // response represents the francs inflow side of the conversion
        verify(tillTransactionRepository, org.mockito.Mockito.times(2)).save(any()); // two saves: one USD outflow, one francs inflow
    }

    // addExpense — persists the expense and writes an audit record

    @Test
    void addExpense_savesAndReturnsViewDto() {
        ExpenseDto.AddExpenseDto dto = new ExpenseDto.AddExpenseDto();
        dto.setDescription("Office supplies");
        dto.setAmount(BigDecimal.valueOf(45.00));
        dto.setCurrency(Currency.USD); // expenses can be recorded in either USD or francs

        given(expenseRepository.save(any(Expense.class))).willReturn(buildExpense());

        ExpenseDto.ViewExpenseDto result = tillService.addExpense(dto, "admin@dalyda.com");

        assertThat(result.getDescription()).isEqualTo("Office supplies"); // description is preserved from the request
        assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(45.00));
        verify(expenseAuditRepository).save(any()); // every expense must produce an audit trail record
    }

    // getTop5Transactions — returns the five most recent transactions mapped to view DTOs

    @Test
    void getTop5Transactions_returnsMappedList() {
        given(tillTransactionRepository.findTop5ByOrderByTransactionDateDesc())
                .willReturn(List.of(
                        buildTx(TillTransactionType.SALE_INCOME, BigDecimal.valueOf(200.00), Currency.USD))); // one recent transaction

        List<TillTransactionDto.ViewTillTransactionDto> result = tillService.getTop5Transactions();

        assertThat(result).hasSize(1); // one stubbed transaction mapped to one response item
        assertThat(result.get(0).getCurrency()).isEqualTo(Currency.USD); // entity was correctly mapped to the view DTO
    }

    // getAllExpenses — returns expenses ordered by date descending

    @Test
    void getAllExpenses_returnsMappedPage() {
        given(expenseRepository.findAllByOrderByExpenseDateDesc(any()))
                .willReturn(new PageImpl<>(List.of(buildExpense()))); // most recent expenses come first

        var result = tillService.getAllExpenses(new PageDto());

        assertThat(result.getContent()).hasSize(1); // page contains exactly the one stubbed expense
        assertThat(result.getContent().get(0).getDescription()).isEqualTo("Office supplies"); // entity was correctly mapped to the DTO
    }
}
