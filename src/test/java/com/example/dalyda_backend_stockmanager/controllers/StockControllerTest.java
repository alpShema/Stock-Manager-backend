package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.StockDto;
import com.example.dalyda_backend_stockmanager.services.Impl.JwtServiceImpl;
import com.example.dalyda_backend_stockmanager.services.StockService;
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
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Loads only the StockController bean — no database, no full application context
@WebMvcTest(StockController.class)
@ActiveProfiles("test") // activates application-test.properties so no real DB is needed
@WithMockUser(authorities = "SUPER_ADMIN") // all tests run as SUPER_ADMIN unless overridden per method
class StockControllerTest {

    @Autowired MockMvc mockMvc; // pre-configured MockMvc provided by @WebMvcTest
    @Autowired ObjectMapper objectMapper; // used to serialize request bodies to JSON

    // Security infrastructure beans required by the JWT filter chain
    @MockitoBean StockService stockService;
    @MockitoBean JwtServiceImpl jwtServiceImpl;
    @MockitoBean UserDetailsService userDetailsService;
    @MockitoBean TokenRevocationService tokenRevocationService;
    @MockitoBean AuthenticationProvider authenticationProvider;
    @MockitoBean AuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean AccessDeniedHandler accessDeniedHandler;

    // reusable response object shared across tests that need a valid stock view DTO
    private StockDto.ViewStockDto sampleStock() {
        StockDto.ViewStockDto s = new StockDto.ViewStockDto();
        s.setCode("ITEM001"); s.setName("Rice Bag");
        s.setContainerName("Warehouse A"); s.setQuantity(100);
        s.setWeight("KG_50"); s.setPrice(BigDecimal.valueOf(25.00));
        s.setRecordedBy("admin@dalyda.com"); s.setCreatedAt(LocalDateTime.now());
        return s;
    }

    @Test
    void addStock_withValidData_returns201() throws Exception {
        StockDto.AddStockDto dto = new StockDto.AddStockDto();
        dto.setCode("ITEM001"); dto.setName("Rice Bag");
        dto.setContainerName("Warehouse A"); dto.setQuantity(100);
        dto.setWeight("KG_50"); dto.setPrice(BigDecimal.valueOf(25.00));

        given(stockService.addStock(any(StockDto.AddStockDto.class), anyString()))
                .willReturn(sampleStock()); // service is stubbed so the controller can complete the request

        mockMvc.perform(post("/api/v1/stock/add")
                        .with(csrf()) // required for POST — MockMvc enforces CSRF even when the app disables it
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated()) // controller returns 201 on success
                .andExpect(jsonPath("$.data.code").value("ITEM001"))
                .andExpect(jsonPath("$.data.name").value("Rice Bag"));
    }

    @Test
    @WithAnonymousUser // overrides class-level @WithMockUser — simulates a request with no token
    void addStock_withoutAuth_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/stock/add")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized()); // all stock endpoints require authentication
    }

    @Test
    void getAllStock_returnsPagedResult() throws Exception {
        Page<StockDto.ViewStockDto> page = new PageImpl<>(List.of(sampleStock())); // wraps one item in a Page
        given(stockService.viewAllStock(any())).willReturn(page);

        mockMvc.perform(get("/api/v1/stock/")
                        .param("page", "0").param("size", "10")) // pagination params passed as query params
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray()) // paged response wraps items under $.data.content
                .andExpect(jsonPath("$.data.content[0].code").value("ITEM001"));
    }

    @Test
    void searchStock_byKeyword_returnsMatchingResults() throws Exception {
        Page<StockDto.ViewStockDto> page = new PageImpl<>(List.of(sampleStock()));
        given(stockService.searchStock(any(), any(), any())).willReturn(page); // any() used because containerName may be null when not provided

        mockMvc.perform(get("/api/v1/stock/search")
                        .param("keyword", "Rice") // only keyword is sent — containerName defaults to null
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("Rice Bag"));
    }

    @Test
    void getTotalStock_returnsCount() throws Exception {
        given(stockService.getTotalStock()).willReturn(58); // total distinct stock units across all containers

        mockMvc.perform(get("/api/v1/stock/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(58)); // integer count nested under $.data
    }

    @Test
    void getTotalStockValue_returnsAmount() throws Exception {
        given(stockService.getTotalStockPrice()).willReturn(BigDecimal.valueOf(12450.00)); // total monetary value of all stock

        mockMvc.perform(get("/api/v1/stock/value"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(12450.00));
    }

    @Test
    void lookupByCode_withExistingCode_returnsStockInfo() throws Exception {
        StockDto.StockLookupDto lookup = new StockDto.StockLookupDto("ITEM001", "Rice Bag", "KG_50", null); // null message means single clean result
        given(stockService.lookupByCode("ITEM001")).willReturn(lookup);

        mockMvc.perform(get("/api/v1/stock/lookup/ITEM001")) // code is a path variable, not a query param
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Rice Bag"))
                .andExpect(jsonPath("$.data.weight").value("KG_50"));
    }

    @Test
    void getContainerNames_returnsList() throws Exception {
        given(stockService.getDistinctContainerNames())
                .willReturn(List.of("Warehouse A", "Warehouse B")); // deduplicated list of container names

        mockMvc.perform(get("/api/v1/stock/container/names"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("Warehouse A")); // flat array under $.data
    }

    @Test
    void updateStock_withValidData_returns200() throws Exception {
        UUID id = UUID.randomUUID(); // random ID used as the path variable
        StockDto.UpdateStockDto dto = new StockDto.UpdateStockDto();
        dto.setQuantity(150); dto.setPrice(BigDecimal.valueOf(28.00)); // only quantity and price are being updated

        StockDto.ViewStockDto updated = sampleStock();
        updated.setQuantity(150); // simulate the service returning the updated entity
        given(stockService.updateStock(eq(id), any(StockDto.UpdateStockDto.class), anyString()))
                .willReturn(updated);

        mockMvc.perform(put("/api/v1/stock/update/" + id) // ID is part of the URL path
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(150)); // response reflects the updated quantity
    }

    @Test
    void deleteStock_withValidId_returns200() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/stock/delete/" + id).with(csrf()))
                .andExpect(status().isOk());

        verify(stockService).deleteStock(eq(id), anyString()); // confirms the service was actually called with the right ID
    }
}
