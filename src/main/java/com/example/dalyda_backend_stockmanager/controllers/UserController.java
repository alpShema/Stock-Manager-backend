package com.example.dalyda_backend_stockmanager.controllers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.UserDto;
import com.example.dalyda_backend_stockmanager.entities.Role;
import com.example.dalyda_backend_stockmanager.responses.GenericResponse;
import com.example.dalyda_backend_stockmanager.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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

/** REST controller for user management — registration, updates, deletion, and audit trails. */
@Tag(name = "Users", description = "Manage system users.")
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/user")
@PreAuthorize("hasAnyAuthority('ADMIN', 'SUPER_ADMIN')")
public class UserController {

    private final UserService userService;

    /** Creates a new user account with the given role; sends a temporary password to the new user's email. */
    @Operation(summary = "Register new user", description = "Create a new user account.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can register new users
    @PostMapping("/registration")
    public ResponseEntity<GenericResponse<UserDto.ViewUserDto>> userRegistration(
            @Valid @RequestBody UserDto.SignupDto signupDto, // validates the request body against SignupDto constraints
            @RequestParam Role role, // role is passed as a query param
            Authentication authentication) { // captures the logged-in admin who is creating this user
        var user = userService.signup(signupDto, role, authentication.getName()); // delegates user creation to the service layer
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse<>("User Registered Successfully", user));
    }

    /** Allows any authenticated user to update their own password after verifying their current password. */
    @Operation(summary = "Change own password", description = "Allows any authenticated user to change their own password.")
    @PreAuthorize("isAuthenticated()") // any logged-in user can change their own password
    @PostMapping("/password/change")
    public ResponseEntity<GenericResponse<String>> changePassword(
            @Valid @RequestBody UserDto.ChangePasswordDto changePasswordDto, // validates the request body
            Authentication authentication) { // holds the currently authenticated user's details
        userService.changePassword(authentication.getName(), changePasswordDto); // delegates password change to service
        return ResponseEntity.ok(new GenericResponse<>("Password changed successfully", null));
    }

    /** Resets the target user's password to a new temporary password and emails it to them. */
    @Operation(summary = "Reset user password", description = "Super Admin resets a user's password to a new temporary password.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can reset other users' passwords
    @PostMapping("/password/reset")
    public ResponseEntity<GenericResponse<String>> defaultPassword(
            @Email(message = "Invalid Email Format")
            @NotBlank(message = "Email is required")
            @RequestParam String email) { // target user's email passed as a query param
        var userEmail = userService.passwordReset(email); // generates and sends a new temporary password
        return ResponseEntity.ok(new GenericResponse<>("Password Reset Successful, a default password was sent to your email", userEmail));
    }

    /** Public endpoint — sends a temporary password to the given email if an account exists. */
    @SecurityRequirements // no Bearer token required for this endpoint
    @Operation(summary = "Forgot password", description = "Any user can request a password reset by email. If the email exists in the system, a temporary password is sent.")
    @PostMapping("/password/forgot")
    @PreAuthorize("permitAll()")
    public ResponseEntity<GenericResponse<String>> forgotPassword(@Valid @RequestBody UserDto.ForgotPasswordDto forgotPasswordDto) {
        userService.forgotPassword(forgotPasswordDto.getEmail()); // triggers password reset email if account exists
        return ResponseEntity.ok(new GenericResponse<>("If an account exists for this email, a temporary password has been sent.", forgotPasswordDto.getEmail()));
    }

    /** Returns the total count of all registered users across every role. */
    @Operation(summary = "Total users count", description = "Returns the total number of registered user accounts across all roles.")
    @GetMapping("/count/total")
    public ResponseEntity<GenericResponse<Long>> getTotalUsers() {
        var totalUsers = userService.getTotalUsers(); // fetches total user count from service
        return ResponseEntity.ok(new GenericResponse<>("Total users", totalUsers));
    }

    /** Returns the count of accounts assigned the ADMIN role. */
    @Operation(summary = "Total admins count", description = "Returns the number of accounts with the ADMIN role.")
    @GetMapping("/count/admins")
    public ResponseEntity<GenericResponse<Long>> getTotalAdmins() {
        var totalAdmins = userService.getTotalAdmins(); // fetches admin count from service
        return ResponseEntity.ok(new GenericResponse<>("Total admins", totalAdmins));
    }

    /** Returns the count of accounts assigned the SUPER_ADMIN role. */
    @Operation(summary = "Total super admins count", description = "Returns the number of accounts with the SUPER_ADMIN role.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can see this count
    @GetMapping("/count/super-admins")
    public ResponseEntity<GenericResponse<Long>> getTotalSuperAdmins() {
        var totalSuperAdmins = userService.getTotalSuperAdmins(); // fetches super admin count from service
        return ResponseEntity.ok(new GenericResponse<>("Total super admins", totalSuperAdmins));
    }

    /** Returns a paginated list of all registered users */
    @Operation(summary = "All users", description = "Returns all registered users ordered")
    @GetMapping("/")
    public ResponseEntity<GenericResponse<Page<UserDto.ViewUserDto>>> getAllUsers(PageDto page) { // pagination params page number and size from query
        var allUsers = userService.getAllUsers(page);
        return ResponseEntity.ok(new GenericResponse<>("Users list", allUsers));
    }

    /** Searches users by first name, last name, or email using a case-insensitive partial match. */
    @Operation(summary = "Search users", description = "Partial match on first name, last name, or email. Case-insensitive.")
    @GetMapping("/search")
    public ResponseEntity<GenericResponse<Page<UserDto.ViewUserDto>>> searchUsers(
            @RequestParam String keyword, // search term matched against name and email fields
            PageDto page) { // pagination params from query
        var searchUsers = userService.searchUsers(keyword, page);
        return ResponseEntity.ok(new GenericResponse<>("Search results", searchUsers));
    }

    /** Updates a user's profile fields. All fields are optional. */
    @Operation(summary = "Update user", description = "Update a user's first name or last name")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can update user profiles
    @PutMapping("/update/{id}")
    public ResponseEntity<GenericResponse<UserDto.ViewUserDto>> updateUser(
            @PathVariable UUID id, // extracts the user UUID
            @Valid @RequestBody UserDto.UpdateUserDto updateDto, // validates the update request body
            Authentication authentication) { // holds the currently authenticated user's details
        var user = userService.updateUser(id, updateDto, authentication.getName());
        return ResponseEntity.ok(new GenericResponse<>("User updated", user));
    }

    /** Permanently deletes a user account by ID. */
    @Operation(summary = "Delete user", description = "Permanently delete a user account.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can delete users
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<GenericResponse<String>> deleteUser(
            @PathVariable UUID id, // extracts the user UUID from the URL path
            @AuthenticationPrincipal UserDetails userDetails) { // holds the currently authenticated user's details
        userService.deleteUser(id, userDetails.getUsername());
        return ResponseEntity.ok(new GenericResponse<>("User deleted", null));
    }

    /** Returns a paginated audit trail of activities in user */
    @Operation(summary = "User audit trail", description = "Returns a paginated audit trail of activities in user.")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')") // only SUPER_ADMIN can view audit trails
    @GetMapping("/audit-trail")
    public ResponseEntity<GenericResponse<Page<AuditTrailDto>>> getUserAuditTrail(PageDto page) { // pagination params from query
        var userAuditTrail = userService.getUserAuditTrail(page); // fetches full user audit history
        return ResponseEntity.ok(new GenericResponse<>("User audit trail", userAuditTrail));
    }
}
