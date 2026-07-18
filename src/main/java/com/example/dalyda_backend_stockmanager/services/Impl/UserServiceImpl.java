package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.AuditTrailDto;
import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import com.example.dalyda_backend_stockmanager.dtos.UserDto;
import com.example.dalyda_backend_stockmanager.entities.*;
import com.example.dalyda_backend_stockmanager.exceptions.BusinessException;
import com.example.dalyda_backend_stockmanager.exceptions.ResourceNotFoundException;
import com.example.dalyda_backend_stockmanager.mappers.UserMapper;
import com.example.dalyda_backend_stockmanager.repositories.*;
import com.example.dalyda_backend_stockmanager.services.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Handles all business logic for user registration, authentication, password management, and auditing. */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserAuditRepository userAuditRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final AuthenticationManager authenticationManager;
    private final JwtServiceImpl jwtService;
    private final PageServiceImpl pageService;

    @Value("${app.mail.from}")
    private String mailFrom; // sender address injected from application.properties

    /** Generates a random UUID string to use as a temporary password. */
    private String generateRandomPassword() {
        return UUID.randomUUID().toString(); // UUID gives a long unique string that is hard to guess
    }

    /** Sends a plain-text email. Failures are silently ignored so they never break the calling operation. */
    private void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    /**
     * Registers a new user. Throws DuplicateKeyException if the email is already in use.
     * A random temporary password is generated, encoded, and emailed to the new user.
     */
    @Override
    @Transactional
    public UserDto.ViewUserDto signup(UserDto.SignupDto signupDto, Role role, String performedBy) {
        Users user = UserMapper.toEntity(signupDto); // map DTO fields to a new Users entity
        if (userRepository.existsByEmail(user.getEmail())) throw new DuplicateKeyException("Email already in use"); // reject duplicate emails before saving
        String rawPassword = generateRandomPassword(); // generate a temporary password to send via email
        user.setPassword(passwordEncoder.encode(rawPassword)); // store only the BCrypt hash, never the plain text
        user.setRole(role);
        userRepository.save(user);
        sendEmail(user.getEmail(), "Welcome to DALYDA",
                "Hello " + user.getFirstname() + ",\n\nWelcome to DALYDA. Your temporary password is: " + rawPassword +
                "\n\nPlease log in and change it.\n\nThank you.");
        logAudit(user.getId(), StockAuditAction.ADD, performedBy, "User registered: " + user.getEmail());
        return UserMapper.toView(user);
    }

    /** Authenticates the user and returns a signed JWT token on success. */
    @Override
    public String logIn(UserDto.LoginDto loginDto) {
        authenticationManager.authenticate( // throws BadCredentialsException if email/password don't match
                new UsernamePasswordAuthenticationToken(loginDto.getEmail(), loginDto.getPassword()));
        var user = userRepository.findByEmail(loginDto.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User Not Found"));
        return jwtService.generateToken(user); // generate and return a signed JWT for the authenticated user
    }

    /** Admin-initiated password reset — generates a new temporary password and emails it to the user. */
    @Override
    @Transactional
    public String passwordReset(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Email does not exist"));
        String password = generateRandomPassword(); // generate a new temporary password
        user.setPassword(passwordEncoder.encode(password)); // store only the hash
        userRepository.save(user);
        sendEmail(email, "Reset Password",
                "Hello,\n\nYour new Password is: " + password + "\n\nPlease log in and update your password.\n\nThank you.");
        logAudit(user.getId(), StockAuditAction.UPDATE, "admin", "Password reset for " + email);
        return email;
    }

    /** Self-service password reset — sends a temporary password without requiring authentication. */
    @Override
    @Transactional
    public void forgotPassword(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Email does not exist"));
        String password = generateRandomPassword(); // generate a new temporary password
        user.setPassword(passwordEncoder.encode(password)); // store only the hash
        userRepository.save(user);
        sendEmail(email, "Forgot Password - DALYDA",
                "Hello,\n\nYou requested a password reset. Your new temporary password is: " + password +
                "\n\nIf you did not request this, please contact your administrator.\n\nThank you.");
        logAudit(user.getId(), StockAuditAction.UPDATE, email, "Forgot password requested");
    }

    /** Returns the total count of all user accounts regardless of role. */
    @Override
    public long getTotalUsers() {
        return userRepository.count(); // Spring Data built-in count — no custom query needed
    }

    /** Returns the count of accounts with the ADMIN role. */
    @Override
    public long getTotalAdmins() {
        return userRepository.countByRole(Role.ADMIN);
    }

    /** Returns the count of accounts with the SUPER_ADMIN role. */
    @Override
    public long getTotalSuperAdmins() {
        return userRepository.countByRole(Role.SUPER_ADMIN);
    }

    /** Returns a paginated list of all users ordered by creation date descending. */
    @Override
    public Page<UserDto.ViewUserDto> getAllUsers(PageDto pageDto) {
        return userRepository.findAllByOrderByCreatedAtDesc(pageService.getPageable(pageDto))
                .map(UserMapper::toView); // convert each entity to the view DTO
    }

    /** Returns a paginated list of users whose first name, last name, or email partially matches the keyword. */
    @Override
    public Page<UserDto.ViewUserDto> searchUsers(String keyword, PageDto pageDto) {
        return userRepository
                .findByFirstnameContainingIgnoreCaseOrLastnameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        keyword, keyword, keyword, // same keyword matched against three separate columns
                        pageService.getPageable(pageDto))
                .map(UserMapper::toView);
    }

    /** Updates a user's first name, last name, phone number, or role. Only non-null fields are changed. */
    @Override
    @Transactional
    public UserDto.ViewUserDto updateUser(UUID id, UserDto.UpdateUserDto dto, String performedBy) {
        Users user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserMapper.applyUpdate(user, dto); // applies only non-null fields from dto
        userRepository.save(user);
        logAudit(id, StockAuditAction.UPDATE, performedBy, "User updated: " + user.getEmail());
        return UserMapper.toView(user);
    }

    /** Permanently deletes a user account after recording the deletion in the audit trail. */
    @Override
    @Transactional
    public void deleteUser(UUID id, String performedBy) {
        Users user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        logAudit(id, StockAuditAction.DELETE, performedBy, "User deleted: " + user.getEmail()); // audit before delete so we still have the email
        userRepository.delete(user);
    }

    /**
     * Allows a user to change their own password. Verifies the current password before applying the change.
     * Throws BusinessException if the current password is wrong or the new passwords do not match.
     */
    @Override
    @Transactional
    public void changePassword(String email, UserDto.ChangePasswordDto dto) {
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) // validate confirmation before hitting the DB
            throw new BusinessException("New password and confirm password do not match");
        Users user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) // verify current password against stored hash
            throw new BusinessException("Current password is incorrect");
        user.setPassword(passwordEncoder.encode(dto.getNewPassword())); // store only the new hash
        userRepository.save(user);
        logAudit(user.getId(), StockAuditAction.UPDATE, email, "Password changed by user");
    }

    /** Returns a paginated audit trail of all actions performed on any user account. */
    @Override
    public Page<AuditTrailDto> getUserAuditTrail(PageDto pageDto) {
        return userAuditRepository.findAllByOrderByPerformedAtDesc(pageService.getPageable(pageDto))
                .map(UserMapper::toAuditDto); // convert each audit entity to the generic audit DTO
    }

    /** Saves an audit entry recording who performed what action on which user account and when. */
    private void logAudit(UUID userId, StockAuditAction action, String performedBy, String details) {
        userAuditRepository.save(UserMapper.toAuditEntity(userId, action, performedBy, details));
    }
}
