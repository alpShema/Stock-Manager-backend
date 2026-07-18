package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.SalesDto;
import com.example.dalyda_backend_stockmanager.entities.Sales;
import com.example.dalyda_backend_stockmanager.entities.Stock;
import com.example.dalyda_backend_stockmanager.exceptions.InsufficientStockException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.repositories.SalesAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.SalesRepository;
import com.example.dalyda_backend_stockmanager.repositories.StockRepository;
import com.example.dalyda_backend_stockmanager.repositories.TillTransactionRepository;
import com.example.dalyda_backend_stockmanager.services.Impl.PageServiceImpl;
import com.example.dalyda_backend_stockmanager.services.Impl.SalesServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

// Pure unit test — no Spring context, no HTTP layer, no database
@ExtendWith(MockitoExtension.class)
class SalesServiceImplTest {

    // repository mocks — dependencies injected into the service under test
    @Mock SalesRepository salesRepository;
    @Mock SalesAuditRepository salesAuditRepository;
    @Mock StockRepository stockRepository; // sales directly reduce stock quantity, so stock repo is needed
    @Mock TillTransactionRepository tillTransactionRepository;
    @Mock PageServiceImpl pageService;

    @InjectMocks SalesServiceImpl salesService; // Mockito injects the mocks above into this instance

    // builds a Stock entity with the given quantity and price for use in stub setup
    private Stock buildStock(int qty, BigDecimal price) {
        Stock s = new Stock();
        s.setId(UUID.randomUUID());
        s.setCode("ITEM001"); s.setName("Rice Bag");
        s.setQuantity(qty); s.setContainerName("Warehouse A");
        s.setWeight("KG_50"); s.setPrice(price); // price is also the minimum floor for sale price validation
        s.setRecordedBy("admin@dalyda.com");
        return s;
    }

    // builds a Sale entity returned by the repository save stub
    private Sales buildSale() {
        Sales s = new Sales();
        s.setId(UUID.randomUUID());
        s.setCode("ITEM001"); s.setName("Rice Bag");
        s.setQuantity(5); s.setPrice(BigDecimal.valueOf(28.00));
        s.setTotalPrice(BigDecimal.valueOf(140.00)); // 5 * 28
        s.setDate(LocalDate.now()); s.setRecordedBy("user@dalyda.com");
        return s;
    }

    // builds an AddSaleDto with the given quantity and price — code is always ITEM001
    private SalesDto.AddSaleDto buildAddDto(int qty, BigDecimal price) {
        SalesDto.AddSaleDto dto = new SalesDto.AddSaleDto();
        dto.setCode("ITEM001"); dto.setQuantity(qty);
        dto.setPrice(price); dto.setDate(LocalDate.now());
        return dto;
    }

    // getTodaySalesCount — returns 0 when repository returns null (no sales recorded today)

    @Test
    void getTodaySalesCount_whenNull_returnsZero() {
        given(salesRepository.getTodaySalesCount(any())).willReturn(null); // SUM query returns null when there are no rows
        assertThat(salesService.getTodaySalesCount()).isZero(); // service must convert null to 0
    }

    @Test
    void getTodaySalesCount_returnsRepositoryValue() {
        given(salesRepository.getTodaySalesCount(any())).willReturn(7L); // Long return type from the @Query SUM
        assertThat(salesService.getTodaySalesCount()).isEqualTo(7); // service narrows Long to int for the response
    }

    // getTodaySalesAmount — returns BigDecimal.ZERO when repository returns null

    @Test
    void getTodaySalesAmount_whenNull_returnsZero() {
        given(salesRepository.getTodaySalesAmount(any())).willReturn(null); // SUM query returns null when there are no rows
        assertThat(salesService.getTodaySalesAmount()).isZero(); // service must convert null to ZERO
    }

    @Test
    void getTodaySalesAmount_returnsRepositoryValue() {
        given(salesRepository.getTodaySalesAmount(any())).willReturn(BigDecimal.valueOf(196.00));
        assertThat(salesService.getTodaySalesAmount()).isEqualByComparingTo(BigDecimal.valueOf(196.00)); // isEqualByComparingTo ignores scale differences
    }

    // addSale — three guard checks before saving: stock exists, quantity is sufficient, price meets floor

    @Test
    void addSale_whenStockCodeNotFound_throwsResourceNotFoundException() {
        SalesDto.AddSaleDto dto = buildAddDto(5, BigDecimal.valueOf(28.00)); // extracted before the lambda to satisfy single-throw rule
        given(stockRepository.findByCode("ITEM001")).willReturn(Optional.empty()); // no stock with this code in the system

        assertThatThrownBy(() -> salesService.addSale(dto, "user"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ITEM001"); // error message must include the requested code for debugging
    }

    @Test
    void addSale_whenInsufficientStock_throwsInsufficientStockException() {
        SalesDto.AddSaleDto dto = buildAddDto(5, BigDecimal.valueOf(28.00)); // requesting 5 units
        given(stockRepository.findByCode("ITEM001"))
                .willReturn(Optional.of(buildStock(3, BigDecimal.valueOf(25.00)))); // only 3 units available

        assertThatThrownBy(() -> salesService.addSale(dto, "user"))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Rice Bag"); // error message must name the item for the user-facing error
    }

    @Test
    void addSale_whenPriceBelowFloor_throwsIllegalArgumentException() {
        SalesDto.AddSaleDto dto = buildAddDto(5, BigDecimal.valueOf(10.00)); // 10 is below the floor of 25
        given(stockRepository.findByCode("ITEM001"))
                .willReturn(Optional.of(buildStock(100, BigDecimal.valueOf(25.00)))); // stock price sets the minimum sale price

        assertThatThrownBy(() -> salesService.addSale(dto, "user"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minimum"); // error message must tell the caller what constraint was violated
    }

    @Test
    void addSale_withValidData_deductsStockAndSavesWithAudit() {
        Stock stock = buildStock(100, BigDecimal.valueOf(25.00)); // 100 units available, floor price 25
        given(stockRepository.findByCode("ITEM001")).willReturn(Optional.of(stock));
        given(stockRepository.save(any(Stock.class))).willReturn(stock); // stock entity is saved after quantity deduction
        given(salesRepository.save(any(Sales.class))).willReturn(buildSale());

        SalesDto.ViewSaleDto result = salesService.addSale(buildAddDto(5, BigDecimal.valueOf(28.00)), "user");

        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo("ITEM001");
        assertThat(stock.getQuantity()).isEqualTo(95); // 100 - 5 = 95 units remaining after the sale
        verify(salesAuditRepository).save(any()); // every sale must produce an audit trail record
    }

    // deleteSale — restores stock quantity on delete; handles missing stock gracefully

    @Test
    void deleteSale_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        given(salesRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing sale record

        assertThatThrownBy(() -> salesService.deleteSale(id, "user"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteSale_whenFound_restoresStockQuantityAndDeletes() {
        Sales sale = buildSale(); // qty = 5
        Stock stock = buildStock(10, BigDecimal.valueOf(25.00)); // 10 units currently in stock

        given(salesRepository.findById(sale.getId())).willReturn(Optional.of(sale));
        given(stockRepository.findByCode("ITEM001")).willReturn(Optional.of(stock)); // stock is found so quantity can be restored

        salesService.deleteSale(sale.getId(), "user");

        assertThat(stock.getQuantity()).isEqualTo(15); // 10 + 5 restored — stock level goes back up
        verify(salesRepository).delete(sale); // the sale record is removed
        verify(salesAuditRepository).save(any()); // deletion is recorded in the audit trail
    }

    @Test
    void deleteSale_whenStockAlreadyGone_stillDeletesSaleGracefully() {
        Sales sale = buildSale();
        given(salesRepository.findById(sale.getId())).willReturn(Optional.of(sale));
        given(stockRepository.findByCode("ITEM001")).willReturn(Optional.empty()); // stock was removed separately — best-effort restore

        salesService.deleteSale(sale.getId(), "user"); // must not throw even if stock no longer exists

        verify(salesRepository).delete(sale); // sale is still deleted regardless of whether stock was found
    }

    // getRecentSales — maps the top-5 results from the repository

    @Test
    void getRecentSales_returnsMappedList() {
        given(salesRepository.findTop5ByOrderByDateDesc()).willReturn(List.of(buildSale())); // repository returns ordered results

        List<SalesDto.RecentSaleResponse> result = salesService.getRecentSales();

        assertThat(result).hasSize(1); // one stubbed sale mapped to one response item
        assertThat(result.get(0).getCode()).isEqualTo("ITEM001"); // entity was correctly mapped to the response DTO
    }

    // getByCode — throws when no sales exist for the given stock code

    @Test
    void getByCode_whenNoSalesFound_throwsResourceNotFoundException() {
        given(salesRepository.findAllByCode(eq("ITEM001"), any()))
                .willReturn(new PageImpl<>(List.of())); // empty page means no sales exist for this code

        PageDto pageDto = new PageDto(); // extracted before the lambda to satisfy single-throw rule
        assertThatThrownBy(() -> salesService.getByCode("ITEM001", pageDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ITEM001"); // error message must include the requested code for debugging
    }
}
