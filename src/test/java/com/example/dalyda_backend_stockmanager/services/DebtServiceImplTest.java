package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.DebtDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.entities.Debt;
import com.example.dalyda_backend_stockmanager.entities.DebtStatus;
import com.example.dalyda_backend_stockmanager.exceptions.BusinessException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.repositories.DebtAuditRepository;
import com.example.dalyda_backend_stockmanager.repositories.DebtRepository;
import com.example.dalyda_backend_stockmanager.services.Impl.DebtServiceImpl;
import com.example.dalyda_backend_stockmanager.services.Impl.PageServiceImpl;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

// Pure unit test — no Spring context, no HTTP layer, no database
@ExtendWith(MockitoExtension.class)
class DebtServiceImplTest {

    // repository mocks — dependencies injected into the service under test
    @Mock DebtRepository debtRepository;
    @Mock DebtAuditRepository debtAuditRepository;
    @Mock PageServiceImpl pageService;

    @InjectMocks DebtServiceImpl debtService; // Mockito injects the mocks above into this instance

    // builds a Debt entity with the given total and paid amounts; status is derived from the paid amount
    private Debt buildDebt(BigDecimal total, BigDecimal paid) {
        Debt d = new Debt();
        d.setId(UUID.randomUUID());
        d.setCustomerName("John Doe");
        d.setTotalAmount(total);
        d.setAmountPaid(paid);
        d.setRemainingAmount(total.subtract(paid)); // remaining = total - paid
        d.setStatus(paid.compareTo(BigDecimal.ZERO) == 0 ? DebtStatus.PENDING : DebtStatus.PARTIALLY_PAID); // status reflects payment progress
        d.setRecordedBy("user@dalyda.com");
        d.setCreatedAt(LocalDateTime.now());
        return d;
    }

    // addDebt — upsert behaviour: accumulates amount if the customer already has a debt record

    @Test
    void addDebt_whenNoExistingDebt_createsNewRecord() {
        DebtDto.AddDebtDto dto = new DebtDto.AddDebtDto();
        dto.setCustomerName("John Doe"); dto.setAmount(BigDecimal.valueOf(150.00));

        Debt saved = buildDebt(BigDecimal.valueOf(150.00), BigDecimal.ZERO);
        given(debtRepository.findByCustomerNameIgnoreCase("John Doe")).willReturn(Optional.empty()); // no existing debt for this customer
        given(debtRepository.save(any(Debt.class))).willReturn(saved);

        DebtDto.ViewDebtDto result = debtService.addDebt(dto, "user");

        assertThat(result).isNotNull();
        assertThat(result.getCustomerName()).isEqualTo("John Doe");
        verify(debtAuditRepository).save(any()); // every write must produce an audit trail record
    }

    @Test
    void addDebt_whenExistingDebt_accumulatesTotalAmount() {
        DebtDto.AddDebtDto dto = new DebtDto.AddDebtDto();
        dto.setCustomerName("John Doe"); dto.setAmount(BigDecimal.valueOf(50.00)); // adding 50 on top of existing 100

        Debt existing = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        given(debtRepository.findByCustomerNameIgnoreCase("John Doe"))
                .willReturn(Optional.of(existing)); // customer already has an open debt
        given(debtRepository.save(any(Debt.class))).willReturn(existing);

        debtService.addDebt(dto, "user");

        assertThat(existing.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(150.00)); // 100 + 50 = 150, no new record created
        verify(debtAuditRepository).save(any());
    }

    // payDebt — guards against overpayment; sets PARTIALLY_PAID or PAID based on remaining balance

    @Test
    void payDebt_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        given(debtRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing debt record

        DebtDto.PayDebtDto dto = new DebtDto.PayDebtDto();
        dto.setAmountPaid(BigDecimal.valueOf(50.00));

        assertThatThrownBy(() -> debtService.payDebt(id, dto, "user"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void payDebt_whenPaymentExceedsDebt_throwsBusinessException() {
        Debt debt = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        UUID debtId = debt.getId(); // extracted before the lambda to satisfy single-throw rule
        given(debtRepository.findById(debtId)).willReturn(Optional.of(debt));

        DebtDto.PayDebtDto dto = new DebtDto.PayDebtDto();
        dto.setAmountPaid(BigDecimal.valueOf(150.00)); // 150 is more than the 100 total owed

        assertThatThrownBy(() -> debtService.payDebt(debtId, dto, "user"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds"); // error message must explain the constraint violation
    }

    @Test
    void payDebt_withPartialPayment_setsPartiallyPaidStatus() {
        Debt debt = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        given(debtRepository.findById(debt.getId())).willReturn(Optional.of(debt));
        given(debtRepository.save(any(Debt.class))).willReturn(debt); // return same entity after update

        DebtDto.PayDebtDto dto = new DebtDto.PayDebtDto();
        dto.setAmountPaid(BigDecimal.valueOf(40.00)); // paying 40 of 100 — still has 60 remaining

        debtService.payDebt(debt.getId(), dto, "user");

        assertThat(debt.getAmountPaid()).isEqualByComparingTo(BigDecimal.valueOf(40.00)); // paid amount updated
        assertThat(debt.getRemainingAmount()).isEqualByComparingTo(BigDecimal.valueOf(60.00)); // 100 - 40 = 60 still owed
        assertThat(debt.getStatus()).isEqualTo(DebtStatus.PARTIALLY_PAID); // status reflects partial settlement
    }

    @Test
    void payDebt_withFullPayment_setsPaidStatus() {
        Debt debt = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        given(debtRepository.findById(debt.getId())).willReturn(Optional.of(debt));
        given(debtRepository.save(any(Debt.class))).willReturn(debt);

        DebtDto.PayDebtDto dto = new DebtDto.PayDebtDto();
        dto.setAmountPaid(BigDecimal.valueOf(100.00)); // paying the full amount in one go

        debtService.payDebt(debt.getId(), dto, "user");

        assertThat(debt.getRemainingAmount()).isZero(); // nothing left to pay
        assertThat(debt.getStatus()).isEqualTo(DebtStatus.PAID); // status changes to fully settled
    }

    // deleteDebt — throws when the debt ID does not exist; deletes and audits when found

    @Test
    void deleteDebt_whenNotFound_throwsResourceNotFoundException() {
        UUID id = UUID.randomUUID();
        given(debtRepository.findById(id)).willReturn(Optional.empty()); // simulate a missing debt record

        assertThatThrownBy(() -> debtService.deleteDebt(id, "user"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteDebt_whenFound_deletesAndLogsAudit() {
        Debt debt = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        given(debtRepository.findById(debt.getId())).willReturn(Optional.of(debt)); // simulate a found record

        debtService.deleteDebt(debt.getId(), "user");

        verify(debtRepository).delete(debt); // entity is removed from the database
        verify(debtAuditRepository).save(any()); // deletion is recorded in the audit trail
    }

    // getByStatus — filters debts by status and maps to the view DTO

    @Test
    void getByStatus_returnsMappedPage() {
        Debt debt = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        given(pageService.getPageable(any())).willReturn(PageRequest.of(0, 10)); // translate PageDto to a JPA Pageable
        given(debtRepository.findByStatus(eq(DebtStatus.PENDING), any()))
                .willReturn(new PageImpl<>(List.of(debt))); // one PENDING debt matches the filter

        var result = debtService.getByStatus(DebtStatus.PENDING, new PageDto());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getCustomerName()).isEqualTo("John Doe"); // entity was correctly mapped to the DTO
    }

    // getAllDebts — returns all debts ordered by creation date descending

    @Test
    void getAllDebts_returnsMappedPage() {
        Debt debt = buildDebt(BigDecimal.valueOf(100.00), BigDecimal.ZERO);
        given(pageService.getPageable(any())).willReturn(PageRequest.of(0, 10));
        given(debtRepository.findAllByOrderByCreatedAtDesc(any()))
                .willReturn(new PageImpl<>(List.of(debt))); // most recent records come first

        var result = debtService.getAllDebts(new PageDto());

        assertThat(result.getContent()).hasSize(1); // page contains exactly the one stubbed item
    }
}
