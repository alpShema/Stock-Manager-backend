package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.AdvanceDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.entities.Advance;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.repositories.AdvanceAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.AdvanceRepository;
import com.example.dalyda_backend_stockmanager.services.Impl.AdvanceServiceImpl;
import com.example.dalyda_backend_stockmanager.services.Impl.PageServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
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
class AdvanceServiceImplTest {

    // repository mocks — dependencies injected into the service under test
    @Mock AdvanceRepository advanceRepository;
    @Mock AdvanceAuditRepository advanceAuditRepository;
    @Mock PageServiceImpl pageService;

    @InjectMocks AdvanceServiceImpl advanceService; // Mockito injects the mocks above into this instance

    // builds a fully-populated Advance entity for use in test stubs and assertions
    private Advance buildAdvance() {
        Advance a = new Advance();
        a.setId(UUID.randomUUID());
        a.setCustomerName("Alice Buyer");
        a.setAmount(BigDecimal.valueOf(100.00)); // starting amount before any accumulation
        a.setDate(LocalDate.now());
        a.setRecordedBy("user@dalyda.com");
        a.setCreatedAt(LocalDateTime.now());
        return a;
    }

    // addAdvance — upsert behaviour: accumulates amount if the customer already has an advance record

    @Test
    void addAdvance_whenNoExistingRecord_createsNew() {
        AdvanceDto.AddAdvanceDto dto = new AdvanceDto.AddAdvanceDto();
        dto.setCustomerName("Alice Buyer"); dto.setAmount(BigDecimal.valueOf(100.00));

        Advance saved = buildAdvance();
        given(advanceRepository.findByCustomerNameIgnoreCase("Alice Buyer"))
                .willReturn(Optional.empty()); // no existing advance for this customer
        given(advanceRepository.save(any(Advance.class))).willReturn(saved);

        AdvanceDto.ViewAdvanceDto result = advanceService.addAdvance(dto, "user");

        assertThat(result).isNotNull();
        assertThat(result.getCustomerName()).isEqualTo("Alice Buyer");
        verify(advanceAuditRepository).save(any()); // every write must produce an audit trail record
    }

    @Test
    void addAdvance_whenExistingRecord_accumulatesAmount() {
        AdvanceDto.AddAdvanceDto dto = new AdvanceDto.AddAdvanceDto();
        dto.setCustomerName("Alice Buyer"); dto.setAmount(BigDecimal.valueOf(50.00)); // adding 50 on top of existing 100

        Advance existing = buildAdvance(); // amount starts at 100
        given(advanceRepository.findByCustomerNameIgnoreCase("Alice Buyer"))
                .willReturn(Optional.of(existing)); // customer already has an open advance
        given(advanceRepository.save(any(Advance.class))).willReturn(existing);

        advanceService.addAdvance(dto, "user");

        assertThat(existing.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(150.00)); // 100 + 50 = 150, no new record created
        verify(advanceAuditRepository).save(any());
    }

    // updateAdvance — throws when the advance ID does not exist; updates and audits when found

    @Test
    void updateAdvance_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        AdvanceDto.UpdateAdvanceDto dto = new AdvanceDto.UpdateAdvanceDto(); // extracted before the lambda to satisfy single-throw rule
        given(advanceRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing advance record

        assertThatThrownBy(() -> advanceService.updateAdvance(id, dto, "user"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateAdvance_whenFound_updatesAndReturnsDto() {
        Advance advance = buildAdvance();
        AdvanceDto.UpdateAdvanceDto dto = new AdvanceDto.UpdateAdvanceDto();
        dto.setAmount(BigDecimal.valueOf(120.00)); // only the amount is being changed

        given(advanceRepository.findById(advance.getId())).willReturn(Optional.of(advance));
        given(advanceRepository.save(any(Advance.class))).willReturn(advance); // return the same entity after save

        AdvanceDto.ViewAdvanceDto result = advanceService.updateAdvance(advance.getId(), dto, "user");

        assertThat(result).isNotNull();
        verify(advanceAuditRepository).save(any()); // update is recorded in the audit trail
    }

    // deleteAdvance — throws when the advance ID does not exist; deletes and audits when found

    @Test
    void deleteAdvance_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        given(advanceRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing advance record

        assertThatThrownBy(() -> advanceService.deleteAdvance(id, "user"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAdvance_whenFound_deletesAndLogsAudit() {
        Advance advance = buildAdvance();
        given(advanceRepository.findById(advance.getId())).willReturn(Optional.of(advance)); // simulate a found record

        advanceService.deleteAdvance(advance.getId(), "user");

        verify(advanceRepository).delete(advance); // entity is removed from the database
        verify(advanceAuditRepository).save(any()); // deletion is recorded in the audit trail
    }

    // getAllAdvancesSummary — returns a flat list mapping each record to a summary DTO

    @Test
    void getAllAdvancesSummary_returnsMappedList() {
        given(advanceRepository.findAll()).willReturn(List.of(buildAdvance())); // all advances loaded without pagination

        List<AdvanceDto.AdvanceSummaryDto> result = advanceService.getAllAdvancesSummary();

        assertThat(result).hasSize(1); // one stubbed advance mapped to one summary item
        assertThat(result.get(0).getCustomerName()).isEqualTo("Alice Buyer"); // entity was correctly mapped to the summary DTO
    }

    // getAllAdvances — returns advances ordered by creation date descending

    @Test
    void getAllAdvances_returnsMappedPage() {
        given(pageService.getPageable(any())).willReturn(PageRequest.of(0, 10)); // translate PageDto to a JPA Pageable
        given(advanceRepository.findAllByOrderByCreatedAtDesc(any()))
                .willReturn(new PageImpl<>(List.of(buildAdvance()))); // most recent records come first

        var result = advanceService.getAllAdvances(new PageDto());

        assertThat(result.getContent()).hasSize(1); // page contains exactly the one stubbed item
        assertThat(result.getContent().get(0).getCustomerName()).isEqualTo("Alice Buyer"); // entity was correctly mapped to the DTO
    }

    // searchByCustomer — case-insensitive partial match on customer name

    @Test
    void searchByCustomer_returnsMappedPage() {
        given(pageService.getPageable(any())).willReturn(PageRequest.of(0, 10));
        given(advanceRepository.findByCustomerNameContainingIgnoreCase(any(), any()))
                .willReturn(new PageImpl<>(List.of(buildAdvance()))); // partial keyword "Alice" matches "Alice Buyer"

        var result = advanceService.searchByCustomer("Alice", new PageDto());

        assertThat(result.getContent()).hasSize(1); // one record matched the search keyword
    }
}
