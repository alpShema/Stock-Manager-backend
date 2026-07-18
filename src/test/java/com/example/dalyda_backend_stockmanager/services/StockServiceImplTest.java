package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.StockDto;
import com.example.dalyda_backend_stockmanager.entities.Stock;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.repositories.StockAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.StockRepository;
import com.example.dalyda_backend_stockmanager.services.Impl.PageServiceImpl;
import com.example.dalyda_backend_stockmanager.services.Impl.StockServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

// Pure unit test — no Spring context, no HTTP layer, no database
@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    // repository mocks — dependencies injected into the service under test
    @Mock StockRepository stockRepository;
    @Mock StockAuditRepository stockAuditRepository;
    @Mock PageServiceImpl pageServiceImpl;

    @InjectMocks StockServiceImpl stockService; // Mockito injects the mocks above into this instance

    // builds a fully-populated Stock entity for use in test stubs and assertions
    private Stock buildStock() {
        Stock s = new Stock();
        s.setId(UUID.randomUUID());
        s.setCode("ITEM001"); s.setName("Rice Bag");
        s.setQuantity(100); s.setContainerName("Warehouse A");
        s.setWeight("KG_50"); s.setPrice(BigDecimal.valueOf(25.00));
        s.setRecordedBy("admin@dalyda.com");
        s.setCreatedAt(LocalDateTime.now());
        return s;
    }

    // getTotalStock — returns 0 when repository returns null (no stock recorded yet)

    @Test
    void getTotalStock_whenRepositoryReturnsNull_returnsZero() {
        given(stockRepository.getTotalStock()).willReturn(null); // repository returns null when no SUM rows exist
        assertThat(stockService.getTotalStock()).isEqualTo(0); // service must guard against null and default to 0
    }

    @Test
    void getTotalStock_returnsRepositoryValue() {
        given(stockRepository.getTotalStock()).willReturn(58);
        assertThat(stockService.getTotalStock()).isEqualTo(58); // value is passed through as-is
    }

    // getTotalStockPrice — returns BigDecimal.ZERO when repository returns null

    @Test
    void getTotalStockPrice_whenRepositoryReturnsNull_returnsZero() {
        given(stockRepository.getTotalStockPrice()).willReturn(null); // repository returns null when no SUM rows exist
        assertThat(stockService.getTotalStockPrice()).isZero(); // service must guard against null and default to ZERO
    }

    @Test
    void getTotalStockPrice_returnsRepositoryValue() {
        given(stockRepository.getTotalStockPrice()).willReturn(BigDecimal.valueOf(12450.00));
        assertThat(stockService.getTotalStockPrice()).isEqualByComparingTo(BigDecimal.valueOf(12450.00)); // isEqualByComparingTo ignores scale differences (e.g. 12450 vs 12450.00)
    }

    // addStock — persists the entity and writes an audit entry

    @Test
    void addStock_savesEntityAndReturnsViewDto() {
        StockDto.AddStockDto dto = new StockDto.AddStockDto();
        dto.setCode("ITEM001"); dto.setName("Rice Bag");
        dto.setContainerName("Warehouse A"); dto.setQuantity(100);
        dto.setWeight("KG_50"); dto.setPrice(BigDecimal.valueOf(25.00));

        given(stockRepository.save(any(Stock.class))).willReturn(buildStock()); // stub save to return a populated entity

        StockDto.ViewStockDto result = stockService.addStock(dto, "admin@dalyda.com");

        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo("ITEM001");
        assertThat(result.getName()).isEqualTo("Rice Bag");
        verify(stockAuditRepository).save(any()); // every write must produce an audit trail record
    }

    // deleteStock — throws when the stock ID does not exist; deletes and audits when found

    @Test
    void deleteStock_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        given(stockRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing record

        assertThatThrownBy(() -> stockService.deleteStock(id, "admin@dalyda.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString()); // error message must include the requested ID for debugging
    }

    @Test
    void deleteStock_whenFound_deletesAndLogsAudit() {
        Stock stock = buildStock();
        given(stockRepository.findById(stock.getId())).willReturn(Optional.of(stock)); // simulate a found record

        stockService.deleteStock(stock.getId(), "admin@dalyda.com");

        verify(stockRepository).delete(stock); // entity is removed from the database
        verify(stockAuditRepository).save(any()); // deletion is recorded in the audit trail
    }

    // updateStock — throws when the stock ID does not exist; updates and audits when found

    @Test
    void updateStock_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        StockDto.UpdateStockDto dto = new StockDto.UpdateStockDto(); // dto extracted to avoid multiple lambdas
        given(stockRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing record

        assertThatThrownBy(() -> stockService.updateStock(id, dto, "admin"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStock_whenFound_updatesAndReturnsViewDto() {
        Stock stock = buildStock();
        StockDto.UpdateStockDto dto = new StockDto.UpdateStockDto();
        dto.setQuantity(150); // only quantity is changed in this scenario

        given(stockRepository.findById(stock.getId())).willReturn(Optional.of(stock));
        given(stockRepository.save(any(Stock.class))).willReturn(stock); // return the same entity after save

        StockDto.ViewStockDto result = stockService.updateStock(stock.getId(), dto, "admin@dalyda.com");

        assertThat(result).isNotNull();
        verify(stockAuditRepository).save(any()); // update is recorded in the audit trail
    }

    // lookupByCode — three branches: not found, single match, multiple matches (duplicate warning)

    @Test
    void lookupByCode_whenNoResults_throwsResourceNotFoundException() {
        given(stockRepository.findAllByCode("ITEM001")).willReturn(List.of()); // no stock with this code exists

        assertThatThrownBy(() -> stockService.lookupByCode("ITEM001"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ITEM001"); // error message must include the requested code for debugging
    }

    @Test
    void lookupByCode_whenSingleResult_returnsLookupDto() {
        given(stockRepository.findAllByCode("ITEM001")).willReturn(List.of(buildStock())); // exactly one match

        StockDto.StockLookupDto result = stockService.lookupByCode("ITEM001");

        assertThat(result.getCode()).isEqualTo("ITEM001");
        assertThat(result.getName()).isEqualTo("Rice Bag");
        assertThat(result.getMessage()).isNull(); // no warning message when there is exactly one result
    }

    @Test
    void lookupByCode_whenMultipleResults_returnsWarningMessage() {
        given(stockRepository.findAllByCode("ITEM001"))
                .willReturn(List.of(buildStock(), buildStock())); // two entries with the same code — a data integrity issue

        StockDto.StockLookupDto result = stockService.lookupByCode("ITEM001");

        assertThat(result.getMessage()).containsIgnoringCase("more than one"); // service warns the caller about the duplicate
    }

    // getDistinctContainerNames — delegates directly to the repository

    @Test
    void getDistinctContainerNames_delegatesToRepository() {
        given(stockRepository.findDistinctContainerNames())
                .willReturn(List.of("Warehouse A", "Warehouse B")); // deduplicated list from the DB

        List<String> result = stockService.getDistinctContainerNames();

        assertThat(result).containsExactly("Warehouse A", "Warehouse B"); // order is preserved from the repository
    }

    // viewAllStock — maps repository page to ViewStockDto page

    @Test
    void viewAllStock_returnsMappedPage() {
        given(pageServiceImpl.getPageable(any())).willReturn(PageRequest.of(0, 10)); // translate PageDto to a JPA Pageable
        given(stockRepository.findAllStock(any()))
                .willReturn(new PageImpl<>(List.of(buildStock()))); // one result page returned from the DB

        var result = stockService.viewAllStock(new com.example.dalyda_backend_stockmanager.dtos.PageDto());

        assertThat(result.getContent()).hasSize(1); // page contains exactly the one stubbed item
        assertThat(result.getContent().get(0).getCode()).isEqualTo("ITEM001"); // entity was correctly mapped to the DTO
    }
}
