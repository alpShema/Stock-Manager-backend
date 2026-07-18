package com.example.dalyda_backend_stockmanager.services;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.UserDto;
import com.example.dalyda_backend_stockmanager.entities.Role;
import org.springframework.data.domain.Page;

import java.util.UUID;

/** Defines all user management operations including registration, authentication, and audit. */
public interface UserService {

    /** Creates a new user account, assigns the given role, and emails a temporary password. */
    UserDto.ViewUserDto signup(UserDto.SignupDto signupDto, Role role, String performedBy);

    /** Authenticates the user and returns a signed JWT token on success. */
    String logIn(UserDto.LoginDto loginDto);

    /** Resets the password for the given email to a new random value and emails it to the user. */
    String passwordReset(String email);

    /** Handles a public forgot-password request — generates a new temporary password and emails it. */
    void forgotPassword(String email);

    /** Returns the total number of registered user accounts across all roles. */
    long getTotalUsers();

    /** Returns the number of accounts assigned the ADMIN role. */
    long getTotalAdmins();

    /** Returns the number of accounts assigned the SUPER_ADMIN role. */
    long getTotalSuperAdmins();

    /** Returns a paginated list of all users ordered by creation date descending. */
    Page<UserDto.ViewUserDto> getAllUsers(PageDto pageDto);

    /** Returns a paginated list of users whose first name, last name, or email matches the keyword. */
    Page<UserDto.ViewUserDto> searchUsers(String keyword, PageDto pageDto);

    /** Updates the user's first name, last name, phone number, or role. Only provided fields are changed. */
    UserDto.ViewUserDto updateUser(UUID id, UserDto.UpdateUserDto dto, String performedBy);

    /** Permanently deletes a user account and logs the action in the audit trail. */
    void deleteUser(UUID id, String performedBy);

    /** Allows a user to change their own password after verifying their current password. */
    void changePassword(String email, UserDto.ChangePasswordDto dto);

    /** Returns a paginated audit trail of all user actions ordered by date descending. */
    Page<AuditTrailDto> getUserAuditTrail(PageDto pageDto);
}
