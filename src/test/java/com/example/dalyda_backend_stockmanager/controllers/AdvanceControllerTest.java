package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.AdvanceDto;
import com.example.dalyda_backend_stockmanager.services.AdvanceService;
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

// Loads only the AdvanceController bean — no database, no full application context
@WebMvcTest(AdvanceController.class)
@ActiveProfiles("test") // activates application-test.properties so no real DB is needed
@WithMockUser(authorities = "SUPER_ADMIN") // all tests run as SUPER_ADMIN unless overridden per method
class AdvanceControllerTest {

    @Autowired MockMvc mockMvc; // pre-configured MockMvc provided by @WebMvcTest
    @Autowired ObjectMapper objectMapper; // used to serialize request bodies to JSON

    // Security infrastructure beans required by the JWT filter chain
    @MockitoBean AdvanceService advanceService;
    @MockitoBean JwtServiceImpl jwtServiceImpl;
    @MockitoBean UserDetailsService userDetailsService;
    @MockitoBean TokenRevocationService tokenRevocationService;
    @MockitoBean AuthenticationProvider authenticationProvider;
    @MockitoBean AuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean AccessDeniedHandler accessDeniedHandler;

    // reusable response object shared across tests that need a valid advance DTO
    private AdvanceDto.ViewAdvanceDto sampleAdvance() {
        AdvanceDto.ViewAdvanceDto a = new AdvanceDto.ViewAdvanceDto();
        a.setCustomerName("Alice Buyer");
        a.setAmount(BigDecimal.valueOf(100.00));
        a.setDate(LocalDate.now());
        a.setRecordedBy("user@dalyda.com");
        return a;
    }

    @Test
    void addAdvance_withValidData_returns201() throws Exception {
        AdvanceDto.AddAdvanceDto dto = new AdvanceDto.AddAdvanceDto();
        dto.setCustomerName("Alice Buyer");
        dto.setAmount(BigDecimal.valueOf(100.00));

        given(advanceService.addAdvance(any(AdvanceDto.AddAdvanceDto.class), anyString()))
                .willReturn(sampleAdvance()); // service is stubbed so the controller can complete the request

        mockMvc.perform(post("/api/v1/advance/add")
                        .with(csrf()) // required for POST — MockMvc enforces CSRF even when the app disables it
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated()) // controller returns 201 on success
                .andExpect(jsonPath("$.data.customerName").value("Alice Buyer")) // name is passed through from the service
                .andExpect(jsonPath("$.data.amount").value(100.00));
    }

    @Test
    void addAdvance_withMissingCustomerName_returns400() throws Exception {
        AdvanceDto.AddAdvanceDto dto = new AdvanceDto.AddAdvanceDto();
        dto.setAmount(BigDecimal.valueOf(100.00)); // customerName is @NotBlank — omitting it triggers @Valid rejection

        mockMvc.perform(post("/api/v1/advance/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest()); // @Valid on the controller parameter rejects the request before the service is called
    }

    @Test
    void getAdvanceSummary_returnsListOfSummaries() throws Exception {
        AdvanceDto.AdvanceSummaryDto summary = new AdvanceDto.AdvanceSummaryDto();
        summary.setCustomerName("Alice Buyer");
        summary.setAmount(BigDecimal.valueOf(100.00));

        given(advanceService.getAllAdvancesSummary()).willReturn(List.of(summary)); // returns a flat list, not paginated

        mockMvc.perform(get("/api/v1/advance/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray()) // summary endpoint wraps the list under $.data
                .andExpect(jsonPath("$.data[0].customerName").value("Alice Buyer"));
    }

    @Test
    void getAllAdvances_returnsPagedResult() throws Exception {
        Page<AdvanceDto.ViewAdvanceDto> page = new PageImpl<>(List.of(sampleAdvance())); // wraps one item in a Page
        given(advanceService.getAllAdvances(any())).willReturn(page);

        mockMvc.perform(get("/api/v1/advance/")
                        .param("page", "0").param("size", "10")) // pagination params passed as query params
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray()) // paged response wraps items under $.data.content
                .andExpect(jsonPath("$.data.content[0].customerName").value("Alice Buyer"));
    }

    @Test
    void searchAdvances_byCustomerName_returnsResults() throws Exception {
        Page<AdvanceDto.ViewAdvanceDto> page = new PageImpl<>(List.of(sampleAdvance()));
        given(advanceService.searchByCustomer(anyString(), any())).willReturn(page); // any keyword triggers the mock

        mockMvc.perform(get("/api/v1/advance/search")
                        .param("customerName", "Alice") // search keyword sent as a query param
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].customerName").value("Alice Buyer"));
    }

    @Test
    void updateAdvance_withNewAmount_returns200() throws Exception {
        UUID id = UUID.randomUUID(); // random ID used as the path variable
        AdvanceDto.UpdateAdvanceDto dto = new AdvanceDto.UpdateAdvanceDto();
        dto.setAmount(BigDecimal.valueOf(120.00)); // only the amount is being updated

        AdvanceDto.ViewAdvanceDto updated = sampleAdvance();
        updated.setAmount(BigDecimal.valueOf(120.00)); // simulate the service returning the updated value
        given(advanceService.updateAdvance(eq(id), any(AdvanceDto.UpdateAdvanceDto.class), anyString()))
                .willReturn(updated);

        mockMvc.perform(put("/api/v1/advance/update/" + id) // ID is part of the URL path
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(120.00)); // response reflects the updated amount
    }

    @Test
    void deleteAdvance_withValidId_returns200() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/advance/delete/" + id).with(csrf()))
                .andExpect(status().isOk());

        verify(advanceService).deleteAdvance(eq(id), anyString()); // confirms the service was actually called with the right ID
    }

    @Test
    @WithAnonymousUser // overrides class-level @WithMockUser — simulates a request with no token
    void getAllAdvances_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/advance/"))
                .andExpect(status().isUnauthorized()); // all advance endpoints require authentication
    }
}
