package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.SalesDto;
import com.example.dalyda_backend_stockmanager.services.Impl.JwtServiceImpl;
import com.example.dalyda_backend_stockmanager.services.SalesService;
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

// Loads only the SalesController bean — no database, no full application context
@WebMvcTest(SalesController.class)
@ActiveProfiles("test") // activates application-test.properties so no real DB is needed
@WithMockUser(authorities = "SUPER_ADMIN") // all tests run as SUPER_ADMIN unless overridden per method
class SalesControllerTest {

    @Autowired MockMvc mockMvc; // pre-configured MockMvc provided by @WebMvcTest
    @Autowired ObjectMapper objectMapper; // used to serialize request bodies to JSON

    // Security infrastructure beans required by the JWT filter chain
    @MockitoBean SalesService salesService;
    @MockitoBean JwtServiceImpl jwtServiceImpl;
    @MockitoBean UserDetailsService userDetailsService;
    @MockitoBean TokenRevocationService tokenRevocationService;
    @MockitoBean AuthenticationProvider authenticationProvider;
    @MockitoBean AuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean AccessDeniedHandler accessDeniedHandler;

    // reusable response object shared across tests that need a valid sale view DTO
    private SalesDto.ViewSaleDto sampleSale() {
        SalesDto.ViewSaleDto s = new SalesDto.ViewSaleDto();
        s.setCode("ITEM001"); s.setName("Rice Bag");
        s.setQuantity(5); s.setPrice(BigDecimal.valueOf(28.00));
        s.setTotalPrice(BigDecimal.valueOf(140.00)); // 5 * 28
        s.setWeight("KG_50"); s.setContainerName("Warehouse A");
        s.setDate(LocalDate.now()); s.setRecordedBy("user@dalyda.com");
        return s;
    }

    @Test
    void addSale_withValidData_returns201() throws Exception {
        SalesDto.AddSaleDto dto = new SalesDto.AddSaleDto();
        dto.setCode("ITEM001"); dto.setQuantity(5);
        dto.setPrice(BigDecimal.valueOf(28.00)); dto.setDate(LocalDate.now());

        given(salesService.addSale(any(SalesDto.AddSaleDto.class), anyString()))
                .willReturn(sampleSale()); // service is stubbed so the controller can complete the request

        mockMvc.perform(post("/api/v1/sales/add")
                        .with(csrf()) // required for POST — MockMvc enforces CSRF even when the app disables it
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated()) // controller returns 201 on success
                .andExpect(jsonPath("$.data.code").value("ITEM001"))
                .andExpect(jsonPath("$.data.totalPrice").value(140.00)); // total = qty * price
    }

    @Test
    void addSale_withMissingCode_returns400() throws Exception {
        SalesDto.AddSaleDto dto = new SalesDto.AddSaleDto();
        dto.setQuantity(5); dto.setPrice(BigDecimal.valueOf(28.00)); dto.setDate(LocalDate.now()); // code is @NotBlank — omitting it triggers @Valid rejection

        mockMvc.perform(post("/api/v1/sales/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest()); // @Valid on the controller parameter rejects the request before the service is called
    }

    @Test
    void addSale_withZeroQuantity_returns400() throws Exception {
        SalesDto.AddSaleDto dto = new SalesDto.AddSaleDto();
        dto.setCode("ITEM001"); dto.setQuantity(0); // quantity must be @Positive — zero should fail validation
        dto.setPrice(BigDecimal.valueOf(28.00)); dto.setDate(LocalDate.now());

        mockMvc.perform(post("/api/v1/sales/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllSales_returnsPagedResult() throws Exception {
        Page<SalesDto.ViewSaleDto> page = new PageImpl<>(List.of(sampleSale())); // wraps one item in a Page
        given(salesService.getAllSales(any())).willReturn(page);

        mockMvc.perform(get("/api/v1/sales/")
                        .param("page", "0").param("size", "10")) // pagination params passed as query params
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray()) // paged response wraps items under $.data.content
                .andExpect(jsonPath("$.data.content[0].code").value("ITEM001"));
    }

    @Test
    void searchSales_withDateRange_returnsFilteredResults() throws Exception {
        Page<SalesDto.ViewSaleDto> page = new PageImpl<>(List.of(sampleSale()));
        given(salesService.searchSales(any(), any(), any(), any(), any())).willReturn(page); // 5 params: keyword, code, startDate, endDate, pageDto

        mockMvc.perform(get("/api/v1/sales/search")
                        .param("startDate", "2026-01-01") // date range filter
                        .param("endDate", "2026-12-31")
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void getTodaySalesCount_returnsInteger() throws Exception {
        given(salesService.getTodaySalesCount()).willReturn(7); // number of individual sales transactions recorded today

        mockMvc.perform(get("/api/v1/sales/today/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(7));
    }

    @Test
    void getTodaySalesAmount_returnsDecimal() throws Exception {
        given(salesService.getTodaySalesAmount()).willReturn(BigDecimal.valueOf(196.00)); // total revenue collected today

        mockMvc.perform(get("/api/v1/sales/today/amount"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(196.00));
    }

    @Test
    void getRecentSales_returnsTop5List() throws Exception {
        SalesDto.RecentSaleResponse recent = new SalesDto.RecentSaleResponse();
        recent.setCode("ITEM001"); recent.setName("Rice Bag");
        recent.setDate(LocalDate.now()); recent.setContainerName("Warehouse A");
        recent.setRecordedBy("user@dalyda.com"); recent.setQuantity(5);
        recent.setTotalPrice(BigDecimal.valueOf(140.00));

        given(salesService.getRecentSales()).willReturn(List.of(recent)); // returns a flat list of the 5 most recent sales

        mockMvc.perform(get("/api/v1/sales/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray()) // flat array — not paginated
                .andExpect(jsonPath("$.data[0].code").value("ITEM001"));
    }

    @Test
    void deleteSale_withValidId_returns200() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/sales/delete/" + id).with(csrf()))
                .andExpect(status().isOk());

        verify(salesService).deleteSale(eq(id), anyString()); // confirms the service was actually called with the right ID
    }

    @Test
    void getWeeklySalesCount_returnsInteger() throws Exception {
        given(salesService.getWeeklySales()).willReturn(34); // total sales count for the current week

        mockMvc.perform(get("/api/v1/sales/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(34));
    }
}
