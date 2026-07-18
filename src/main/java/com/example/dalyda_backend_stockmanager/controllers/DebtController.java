package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.DebtDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.entities.DebtStatus;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.DebtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

/** REST controller for customer debts — recording, paying, searching, updating, deleting, and auditing debt records. */
@Tag(name = "Debt", description = "Manage customer credit debts.")
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/debt")
@PreAuthorize("hasAnyAuthority('USER', 'ADMIN', 'SUPER_ADMIN')")
public class DebtController {

    private final DebtService debtService;

    /** Records a new customer debt. */
    @Operation(summary = "Add debt", description = "Record a new customer debt.")
    @PostMapping("/add")
    public ResponseEntity<GenericResponse<DebtDto.ViewDebtDto>> addDebt(
            @Valid @RequestBody DebtDto.AddDebtDto debtDto, // validates the request body against AddDebtDto constraints
            Authentication authentication) { // holds the currently authenticated user's details
        var debt = debtService.addDebt(debtDto, authentication.getName()); // delegates debt creation to the service layer
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Debt added successfully", debt));
    }

    /** Records a payment against a debt. */
    @Operation(summary = "Pay debt", description = "Record a payment against an existing debt.")
    @PostMapping("/{id}/pay")
    public ResponseEntity<GenericResponse<DebtDto.ViewDebtDto>> payDebt(
            @PathVariable UUID id, // extracts the debt UUID from the URL path
            @Valid @RequestBody DebtDto.PayDebtDto payDebtDto, // validates the payment request body
            Authentication authentication) { // holds the currently authenticated user's details
        var debt = debtService.payDebt(id, payDebtDto, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Payment recorded", debt));
    }

    /** Returns all debts ordered by creation date descending. */
    @Operation(summary = "All debts", description = "Returns all debts ordered by creation date descending.")
    @GetMapping("/")
    public ResponseEntity<GenericResponse<Page<DebtDto.ViewDebtDto>>> getAllDebts(PageDto page) { // pagination params from query
        var allDebts = debtService.getAllDebts(page); // fetches paginated debts from service
        return ResponseEntity.ok(new GenericResponse<>("Debts list", allDebts));
    }

    /** Searches debts by customer name using a case-insensitive partial match. */
    @Operation(summary = "Search debts by customer name", description = "Partial match on customer name, case-insensitive.")
    @GetMapping("/search")
    public ResponseEntity<GenericResponse<Page<DebtDto.ViewDebtDto>>> searchDebts(
            @RequestParam String customerName, // search term matched against customer name field
            PageDto page) { // pagination params from query
        var searchByCustomer = debtService.searchByCustomer(customerName, page); // delegates search to service
        return ResponseEntity.ok(new GenericResponse<>("Search results", searchByCustomer));
    }

    /** Returns all debts that match the given status . */
    @Operation(summary = "Filter debts by status", description = "Returns all debts with the given status. Accepted values: ")
    @GetMapping("/status/{status}")
    public ResponseEntity<GenericResponse<Page<DebtDto.ViewDebtDto>>> getByStatus(
            @PathVariable DebtStatus status, // extracts the status enum from the URL path
            PageDto page) { // pagination params from query
        var serviceByStatus = debtService.getByStatus(status, page); // fetches debts filtered by status from service
        return ResponseEntity.ok(new GenericResponse<>("Debts by status", serviceByStatus));
    }

    /** Updates the customer name or amount of a debt. All fields optional. */
    @Operation(summary = "Update debt", description = "Update customer name or amount. All fields optional.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can update debts
    @PutMapping("/update/{id}")
    public ResponseEntity<GenericResponse<DebtDto.ViewDebtDto>> updateDebt(
            @PathVariable UUID id, // extracts the debt UUID from the URL path
            @Valid @RequestBody DebtDto.UpdateDebtDto updateDebtDto, // validates the update request body
            Authentication authentication) { // holds the currently authenticated user's details
        var debt = debtService.updateDebt(id, updateDebtDto, authentication.getName()); // delegates update to service
        return ResponseEntity.ok(new GenericResponse<>("Debt updated", debt));
    }

    /** Permanently deletes a debt record.  */
    @Operation(summary = "Delete debt", description = "Permanently delete a debt record.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can delete debts
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<GenericResponse<String>> deleteDebt(
            @PathVariable UUID id, // extracts the debt UUID from the URL path
            Authentication authentication) { // holds the currently authenticated user's details
        debtService.deleteDebt(id, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Debt deleted", null));
    }

    /** Returns a paginated audit trail of all actions on debt records.  */
    @Operation(summary = "Debt audit trail", description = "Returns a paginated audit trail of all actions on debt records.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can view audit trails
    @GetMapping("/audit-trail")
    public ResponseEntity<GenericResponse<Page<AuditTrailDto>>> getDebtAuditTrail(PageDto page) { // pagination params from query
        var debtAuditTrail = debtService.getDebtAuditTrail(page); // fetches full debt audit history
        return ResponseEntity.ok(new GenericResponse<>("Debt audit trail", debtAuditTrail));
    }
}
