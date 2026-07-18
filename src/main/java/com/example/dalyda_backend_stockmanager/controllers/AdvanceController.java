package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.AdvanceDto;
import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.AdvanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

/** REST controller for customer advances — adding, searching, updating, deleting, and auditing advance records. */
@Tag(name = "Advance", description = "Manage customer advance payments.")
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/advance")
@PreAuthorize("hasAnyAuthority('USER', 'ADMIN', 'SUPER_ADMIN')")
public class AdvanceController {

    private final AdvanceService advanceService;

    /** Records a new advance payment; if a record already exists for the customer, the amount is added to it. */
    @Operation(summary = "Add advance", description = "Record a new advance payment.")
    @PostMapping("/add")
    public ResponseEntity<GenericResponse<AdvanceDto.ViewAdvanceDto>> addAdvance(
            @Valid @RequestBody AdvanceDto.AddAdvanceDto advanceDto, // validates the request body against AddAdvanceDto constraints
            Authentication authentication) { // holds the currently authenticated user's details
        var advance = advanceService.addAdvance(advanceDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("Advance added", advance));
    }

    /** Returns a list of all advances showing customer name and amount only. */
    @Operation(summary = "Advances summary", description = "Returns a list of all advances showing customer name and amount only.")
    @GetMapping("/summary")
    public ResponseEntity<GenericResponse<List<AdvanceDto.AdvanceSummaryDto>>> getAllAdvancesSummary() {
        var summary = advanceService.getAllAdvancesSummary(); // fetches lightweight summary list from service
        return ResponseEntity.ok(new GenericResponse<>("Advances summary", summary));
    }

    /** Returns a paginated list of all advances ordered by creation date descending. */
    @Operation(summary = "All advances", description = "Returns all advances ordered by creation date descending.")
    @GetMapping("/")
    public ResponseEntity<GenericResponse<Page<AdvanceDto.ViewAdvanceDto>>> getAllAdvances(
            PageDto page) { // pagination params page number and size from query
        var advances = advanceService.getAllAdvances(page);
        return ResponseEntity.ok(new GenericResponse<>("Advances list", advances));
    }

    /** Searches advances by customer name using a case-insensitive partial match. */
    @Operation(summary = "Search advances by customer", description = "Partial match on customer name, case-insensitive.")
    @GetMapping("/search")
    public ResponseEntity<GenericResponse<Page<AdvanceDto.ViewAdvanceDto>>> searchAdvances(
            @RequestParam String customerName, // search term matched against customer name field
            PageDto page) { // pagination params from query
        var searchResults = advanceService.searchByCustomer(customerName, page);
        return ResponseEntity.ok(new GenericResponse<>("Search results", searchResults));
    }

    /** Updates the customer name or amount in an advance. */
    @Operation(summary = "Update advance", description = "Updates the customer name or amount in an advance.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can update advances
    @PutMapping("/update/{id}")
    public ResponseEntity<GenericResponse<AdvanceDto.ViewAdvanceDto>> updateAdvance(
            @PathVariable UUID id, // extracts the advance UUID from the URL path
            @Valid @RequestBody AdvanceDto.UpdateAdvanceDto updateAdvanceDto, // validates the update request body
            Authentication authentication) { // holds the currently authenticated user's details
        var updatedAdvance = advanceService.updateAdvance(id, updateAdvanceDto, authentication.getName()); // delegates update to service
        return ResponseEntity.ok(new GenericResponse<>("Advance updated", updatedAdvance));
    }

    /** Permanently deletes an advance record.  */
    @Operation(summary = "Delete advance", description = "Permanently deletes an advance record.")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')") // only ADMIN and SUPER_ADMIN can delete advances
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<GenericResponse<String>> deleteAdvance(
            @PathVariable UUID id, // extracts the advance UUID from the URL path
            Authentication authentication) { // holds the currently authenticated user's details
        advanceService.deleteAdvance(id, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("Advance deleted", null));
    }

    /** Returns a paginated audit trail of all actions on advance records. */
    @Operation(summary = "Advance audit trail", description = "Returns an audit trail of all actions on advance records.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    @GetMapping("/audit-trail")
    public ResponseEntity<GenericResponse<Page<AuditTrailDto>>> getAdvanceAuditTrail(
            PageDto page) { // pagination params from query
        var auditTrail = advanceService.getAdvanceAuditTrail(page); // fetches full advance audit history
        return ResponseEntity.ok(new GenericResponse<>("Advance audit trail", auditTrail));
    }
}
