package com.example.dalyda_backend_stockmanager.dtos;

import com.example.dalyda_backend_stockmanager.entities.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** DTOs for the User endpoints — register, login, update, change/reset passwords, and view user profiles. */
public class UserDto {

    /** Full user profile returned by GET endpoints. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ViewUserDto {
        private UUID id;
        private String firstName;
        private String lastName;
        private String email;
        private String phoneNumber;
        private Role role;
        private LocalDateTime createdAt;
    }

    /** Request body for updating a user profile — all fields optional. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class UpdateUserDto {
        private String firstName;
        private String lastName;
        private String phoneNumber;
        private Role role;
    }

    /** Request body for the forgot-password flow — just the account email. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ForgotPasswordDto {
        @Email(message = "Invalid Email Format")
        @NotBlank(message = "Email is required")
        private String email;
    }

    /** Request body for registering a new user account. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SignupDto {
        @NotBlank(message = "firstName can not be blank")
        private String firstName;
        @NotBlank(message = "lastName can not be blank")
        private String lastName;
        @Email(message = "Invalid Email Format")
        @NotBlank(message = "Email is Required")
        private String email;
        private String phoneNumber;
    }

    /** Request body for the login endpoint. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LoginDto {
        @Email(message = "Invalid Email Format")
        @NotBlank(message = "Email can not be blank")
        private String email;
        @NotBlank(message = "Password can not be blank")
        private String password;
    }

    /** Request body for changing an authenticated user's own password. */
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChangePasswordDto {
        @NotBlank(message = "Current password is required")
        private String currentPassword;
        @NotBlank(message = "New password is required")
        private String newPassword;
        @NotBlank(message = "Confirm password is required")
        private String confirmPassword;
    }
}
