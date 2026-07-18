package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.ExpenseDto;
import com.example.dalyda_backend_stockmanager.dtos.TillTransactionDto;
import com.example.dalyda_backend_stockmanager.entities.Currency;
import com.example.dalyda_backend_stockmanager.entities.TillTransactionType;
import com.example.dalyda_backend_stockmanager.services.Impl.JwtServiceImpl;
import com.example.dalyda_backend_stockmanager.services.TillService;
import com.example.dalyda_backend_stockmanager.services.TokenRevocationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Loads only the TillController bean — no database, no full application context
@WebMvcTest(TillController.class)
@ActiveProfiles("test") // activates application-test.properties so no real DB is needed
@WithMockUser(authorities = "SUPER_ADMIN") // all tests run as SUPER_ADMIN unless overridden per method
class TillControllerTest {

    @Autowired MockMvc mockMvc; // pre-configured MockMvc provided by @WebMvcTest
    @Autowired ObjectMapper objectMapper; // used to serialize request bodies to JSON

    // Security infrastructure beans required by the JWT filter chain
    @MockitoBean TillService tillService;
    @MockitoBean JwtServiceImpl jwtServiceImpl;
    @MockitoBean UserDetailsService userDetailsService;
    @MockitoBean TokenRevocationService tokenRevocationService;
    @MockitoBean AuthenticationProvider authenticationProvider;
    @MockitoBean AuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean AccessDeniedHandler accessDeniedHandler;

    // reusable helper — builds a transaction view DTO with the given type, amount, and currency
    private TillTransactionDto.ViewTillTransactionDto sampleTx(TillTransactionType type, BigDecimal amount, Currency currency) {
        TillTransactionDto.ViewTillTransactionDto t = new TillTransactionDto.ViewTillTransactionDto();
        t.setType(type); t.setAmount(amount); t.setCurrency(currency);
        t.setDescription("test"); t.setRecordedBy("admin@dalyda.com");
        t.setTransactionDate(LocalDateTime.now());
        return t;
    }

    // reusable response object shared across tests that need a valid expense view DTO
    private ExpenseDto.ViewExpenseDto sampleExpense() {
        ExpenseDto.ViewExpenseDto e = new ExpenseDto.ViewExpenseDto();
        e.setDescription("Office supplies"); e.setAmount(BigDecimal.valueOf(45.00));
        e.setCurrency(Currency.USD); e.setRecordedBy("admin@dalyda.com");
        e.setExpenseDate(LocalDateTime.now());
        return e;
    }

    @Test
    void getUsdBalance_returnsCurrentBalance() throws Exception {
        given(tillService.getTotalUSD()).willReturn(BigDecimal.valueOf(1250.00)); // net USD balance = inflows - outflows

        mockMvc.perform(get("/api/v1/till/balance/usd"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(1250.00)); // balance nested under $.data
    }

    @Test
    void getFrancsBalance_returnsCurrentBalance() throws Exception {
        given(tillService.getTotalFrancs()).willReturn(BigDecimal.valueOf(850000.00)); // net francs balance = inflows - outflows

        mockMvc.perform(get("/api/v1/till/balance/francs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(850000.00));
    }

    @Test
    void recordTransaction_withValidData_returns201() throws Exception {
        TillTransactionDto.AddTillTransactionDto dto = new TillTransactionDto.AddTillTransactionDto();
        dto.setType(TillTransactionType.SALE_INCOME); // type determines whether it is an inflow or outflow
        dto.setAmount(BigDecimal.valueOf(200.00));
        dto.setCurrency(Currency.USD);

        given(tillService.recordTransaction(any(TillTransactionDto.AddTillTransactionDto.class), anyString()))
                .willReturn(sampleTx(TillTransactionType.SALE_INCOME, BigDecimal.valueOf(200.00), Currency.USD));

        mockMvc.perform(post("/api/v1/till/add/transaction")
                        .with(csrf()) // required for POST — MockMvc enforces CSRF even when the app disables it
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated()) // controller returns 201 on success
                .andExpect(jsonPath("$.data.amount").value(200.00))
                .andExpect(jsonPath("$.data.currency").value("USD")); // currency is serialized as the enum name
    }

    @Test
    void tillToBank_withValidData_returns201() throws Exception {
        TillTransactionDto.TillToBankDto dto = new TillTransactionDto.TillToBankDto();
        dto.setAmount(BigDecimal.valueOf(500.00));
        dto.setCurrency(Currency.USD);
        dto.setDescription("Weekly deposit"); // description is required for till-to-bank transfers

        given(tillService.tillToBank(any(TillTransactionDto.TillToBankDto.class), anyString()))
                .willReturn(sampleTx(TillTransactionType.TILL_TO_BANK, BigDecimal.valueOf(500.00), Currency.USD));

        mockMvc.perform(post("/api/v1/till/till-to-bank")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(500.00));
    }

    @Test
    void francsToUsdConversion_returns201WithUsdEntry() throws Exception {
        TillTransactionDto.RecordConversionDto dto = new TillTransactionDto.RecordConversionDto();
        dto.setFrancsAmount(BigDecimal.valueOf(280000.00));
        dto.setExchangeRate(BigDecimal.valueOf(2800.00)); // 280000 / 2800 = 100 USD

        given(tillService.recordConversion(any(TillTransactionDto.RecordConversionDto.class), anyString()))
                .willReturn(sampleTx(TillTransactionType.FRANC_TO_USD_CONVERSION, BigDecimal.valueOf(100.00), Currency.USD));

        mockMvc.perform(post("/api/v1/till/conversion/francs-to-usd")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.currency").value("USD")) // response shows the USD inflow entry
                .andExpect(jsonPath("$.data.amount").value(100.00)); // computed USD amount = francs / rate
    }

    @Test
    void usdToFrancsConversion_returns201WithFrancsEntry() throws Exception {
        TillTransactionDto.UsdToFrancsDto dto = new TillTransactionDto.UsdToFrancsDto();
        dto.setUsdAmount(BigDecimal.valueOf(100.00));
        dto.setExchangeRate(BigDecimal.valueOf(2800.00)); // 100 * 2800 = 280000 francs

        given(tillService.usdToFrancs(any(TillTransactionDto.UsdToFrancsDto.class), anyString()))
                .willReturn(sampleTx(TillTransactionType.USD_TO_FRANC_CONVERSION, BigDecimal.valueOf(280000.00), Currency.FRANCS));

        mockMvc.perform(post("/api/v1/till/conversion/usd-to-francs")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.currency").value("FRANCS")) // response shows the francs inflow entry
                .andExpect(jsonPath("$.data.amount").value(280000.00)); // computed francs amount = usd * rate
    }

    @Test
    void addExpense_withValidData_returns201() throws Exception {
        ExpenseDto.AddExpenseDto dto = new ExpenseDto.AddExpenseDto();
        dto.setDescription("Office supplies");
        dto.setAmount(BigDecimal.valueOf(45.00));
        dto.setCurrency(Currency.USD); // expenses can be in either USD or francs

        given(tillService.addExpense(any(ExpenseDto.AddExpenseDto.class), anyString()))
                .willReturn(sampleExpense());

        mockMvc.perform(post("/api/v1/till/add/expense")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.description").value("Office supplies"))
                .andExpect(jsonPath("$.data.amount").value(45.00));
    }

    @Test
    void getAllExpenses_returnsPagedResult() throws Exception {
        Page<ExpenseDto.ViewExpenseDto> page = new PageImpl<>(List.of(sampleExpense())); // wraps one item in a Page
        given(tillService.getAllExpenses(any())).willReturn(page);

        mockMvc.perform(get("/api/v1/till/expenses")
                        .param("page", "0").param("size", "10")) // pagination params passed as query params
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray()) // paged response wraps items under $.data.content
                .andExpect(jsonPath("$.data.content[0].description").value("Office supplies"));
    }

    @Test
    void getTop5Transactions_returnsList() throws Exception {
        given(tillService.getTop5Transactions())
                .willReturn(List.of(sampleTx(TillTransactionType.SALE_INCOME, BigDecimal.valueOf(200.00), Currency.USD)));

        mockMvc.perform(get("/api/v1/till/transactions/top5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray()) // flat array — not paginated
                .andExpect(jsonPath("$.data[0].currency").value("USD"));
    }

    @Test
    @WithAnonymousUser // overrides class-level @WithMockUser — simulates a request with no token
    void getUsdBalance_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/till/balance/usd"))
                .andExpect(status().isUnauthorized()); // all till endpoints require authentication
    }
}
