package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.DebtDto;
import com.example.dalyda_backend_stockmanager.entities.DebtStatus;
import com.example.dalyda_backend_stockmanager.services.DebtService;
import com.example.dalyda_backend_stockmanager.services.Impl.JwtServiceImpl;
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
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Loads only the DebtController bean — no database, no full application context
@WebMvcTest(DebtController.class)
@ActiveProfiles("test") // activates application-test.properties so no real DB is needed
@WithMockUser(authorities = "SUPER_ADMIN") // all tests run as SUPER_ADMIN unless overridden per method
class DebtControllerTest {

    @Autowired MockMvc mockMvc; // pre-configured MockMvc provided by @WebMvcTest
    @Autowired ObjectMapper objectMapper; // used to serialize request bodies to JSON

    // Security infrastructure beans required by the JWT filter chain
    @MockitoBean DebtService debtService;
    @MockitoBean JwtServiceImpl jwtServiceImpl;
    @MockitoBean UserDetailsService userDetailsService;
    @MockitoBean TokenRevocationService tokenRevocationService;
    @MockitoBean AuthenticationProvider authenticationProvider;
    @MockitoBean AuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean AccessDeniedHandler accessDeniedHandler;

    // reusable response object shared across tests that need a valid debt view DTO
    private DebtDto.ViewDebtDto sampleDebt() {
        DebtDto.ViewDebtDto d = new DebtDto.ViewDebtDto();
        d.setCustomerName("John Doe");
        d.setAmount(BigDecimal.valueOf(150.00)); // total amount owed
        d.setDate(LocalDate.now());
        d.setRecordedBy("user@dalyda.com");
        return d;
    }

    @Test
    void addDebt_withValidData_returns201() throws Exception {
        DebtDto.AddDebtDto dto = new DebtDto.AddDebtDto();
        dto.setCustomerName("John Doe");
        dto.setAmount(BigDecimal.valueOf(150.00));

        given(debtService.addDebt(any(DebtDto.AddDebtDto.class), anyString()))
                .willReturn(sampleDebt()); // service is stubbed so the controller can complete the request

        mockMvc.perform(post("/api/v1/debt/add")
                        .with(csrf()) // required for POST — MockMvc enforces CSRF even when the app disables it
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated()) // controller returns 201 on success
                .andExpect(jsonPath("$.data.customerName").value("John Doe"))
                .andExpect(jsonPath("$.data.amount").value(150.00));
    }

    @Test
    void addDebt_withMissingCustomerName_returns400() throws Exception {
        DebtDto.AddDebtDto dto = new DebtDto.AddDebtDto();
        dto.setAmount(BigDecimal.valueOf(150.00)); // customerName is @NotBlank — omitting it triggers @Valid rejection

        mockMvc.perform(post("/api/v1/debt/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest()); // @Valid on the controller parameter rejects the request before the service is called
    }

    @Test
    void payDebt_withValidPayment_returns200() throws Exception {
        UUID id = UUID.randomUUID(); // random ID used as the path variable
        DebtDto.PayDebtDto dto = new DebtDto.PayDebtDto();
        dto.setAmountPaid(BigDecimal.valueOf(50.00)); // partial payment against the debt

        DebtDto.ViewDebtDto updated = sampleDebt();
        updated.setAmount(BigDecimal.valueOf(100.00)); // remaining amount after the payment
        given(debtService.payDebt(eq(id), any(DebtDto.PayDebtDto.class), anyString()))
                .willReturn(updated);

        mockMvc.perform(post("/api/v1/debt/" + id + "/pay") // ID and "pay" action are both in the path
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerName").value("John Doe"))
                .andExpect(jsonPath("$.data.amount").value(100.00)); // reflects reduced remaining amount
    }

    @Test
    void payDebt_withZeroAmount_returns400() throws Exception {
        UUID id = UUID.randomUUID();
        DebtDto.PayDebtDto dto = new DebtDto.PayDebtDto();
        dto.setAmountPaid(BigDecimal.ZERO); // amount must be @Positive — zero should fail validation

        mockMvc.perform(post("/api/v1/debt/" + id + "/pay")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllDebts_returnsPagedResult() throws Exception {
        Page<DebtDto.ViewDebtDto> page = new PageImpl<>(List.of(sampleDebt())); // wraps one item in a Page
        given(debtService.getAllDebts(any())).willReturn(page);

        mockMvc.perform(get("/api/v1/debt/")
                        .param("page", "0").param("size", "10")) // pagination params passed as query params
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray()) // paged response wraps items under $.data.content
                .andExpect(jsonPath("$.data.content[0].customerName").value("John Doe"));
    }

    @Test
    void searchDebts_byCustomerName_returnsResults() throws Exception {
        Page<DebtDto.ViewDebtDto> page = new PageImpl<>(List.of(sampleDebt()));
        given(debtService.searchByCustomer(anyString(), any())).willReturn(page); // any keyword triggers the mock

        mockMvc.perform(get("/api/v1/debt/search")
                        .param("customerName", "John") // partial name match sent as a query param
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].customerName").value("John Doe"));
    }

    @Test
    void filterByStatus_PENDING_returnsMatchingDebts() throws Exception {
        Page<DebtDto.ViewDebtDto> page = new PageImpl<>(List.of(sampleDebt()));
        given(debtService.getByStatus(eq(DebtStatus.PENDING), any())).willReturn(page); // only PENDING debts match

        mockMvc.perform(get("/api/v1/debt/status/PENDING") // status is a path variable, not a query param
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void filterByStatus_PAID_returnsEmptyPage() throws Exception {
        Page<DebtDto.ViewDebtDto> empty = new PageImpl<>(List.of()); // no paid debts in this scenario
        given(debtService.getByStatus(eq(DebtStatus.PAID), any())).willReturn(empty);

        mockMvc.perform(get("/api/v1/debt/status/PAID")
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk()) // 200 with an empty content array — not a 404
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void deleteDebt_withValidId_returns200() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/debt/delete/" + id).with(csrf()))
                .andExpect(status().isOk());

        verify(debtService).deleteDebt(eq(id), anyString()); // confirms the service was actually called with the right ID
    }

    @Test
    @WithAnonymousUser // overrides class-level @WithMockUser — simulates a request with no token
    void getAllDebts_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/debt/"))
                .andExpect(status().isUnauthorized()); // all debt endpoints require authentication
    }
}
