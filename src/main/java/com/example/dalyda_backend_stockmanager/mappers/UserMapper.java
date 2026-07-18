package com.example.dalyda_backend_stockmanager.mappers;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.UserDto;
import com.example.dalyda_backend_stockmanager.entities.StockAuditAction;
import com.example.dalyda_backend_stockmanager.entities.UserAudit;
import com.example.dalyda_backend_stockmanager.entities.Users;

import java.time.LocalDateTime;
import java.util.UUID;

/** Utility class for converting between User entities and User DTOs. */
public class UserMapper {

    /** Converts a SignupDto into a new Users entity — does not set password or role (handled separately). */
    public static Users toEntity(UserDto.SignupDto signupDto) {
        Users user = new Users(signupDto.getFirstName(), signupDto.getLastName(), signupDto.getEmail(), signupDto.getPhoneNumber());
        user.setCreatedAt(LocalDateTime.now()); // set explicitly — @PrePersist won't fire because id is pre-assigned
        return user;
    }

    /** Applies non-null fields from UpdateUserDto onto an existing Users entity. */
    public static void applyUpdate(Users user, UserDto.UpdateUserDto dto) {
        if (dto.getFirstName() != null) user.setFirstname(dto.getFirstName());
        if (dto.getLastName() != null) user.setLastname(dto.getLastName());
        if (dto.getPhoneNumber() != null) user.setPhoneNumber(dto.getPhoneNumber());
        if (dto.getRole() != null) user.setRole(dto.getRole());
    }

    /** Converts a Users entity into a ViewUserDto for returning in API responses. */
    public static UserDto.ViewUserDto toView(Users user) {
        return new UserDto.ViewUserDto(user.getId(), user.getFirstname(), user.getLastname(),
                user.getEmail(), user.getPhoneNumber(), user.getRole(), user.getCreatedAt());
    }

    /** Converts a UserAudit entity into an AuditTrailDto for returning in audit trail responses. */
    public static AuditTrailDto toAuditDto(UserAudit a) {
        return new AuditTrailDto(a.getAction(), a.getPerformedBy(), a.getPerformedAt(), a.getDetails());
    }

    /** Maps user audit data into a UserAudit entity ready to be persisted — records the user ID, action type, performer, details, and timestamp. */
    public static UserAudit toAuditEntity(UUID userId, StockAuditAction action, String performedBy, String details){
        UserAudit userAudit = new UserAudit();
        userAudit.setUserId(userId);
        userAudit.setAction(action);
        userAudit.setPerformedBy(performedBy);
        userAudit.setDetails(details);
        userAudit.setPerformedAt(LocalDateTime.now());
        return  userAudit;
    }
}
