package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.entities.RevokedToken;
import com.example.dalyda_backend_stockmanager.repositories.RevokedTokenRepository;
import com.example.dalyda_backend_stockmanager.services.TokenRevocationService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/** Manages JWT token revocation — persists revoked tokens on logout and cleans up expired ones nightly. */
@Service
@RequiredArgsConstructor
@Slf4j
public class TokenRevocationServiceImpl implements TokenRevocationService {

    private final RevokedTokenRepository revokedTokenRepository;
    private final JwtServiceImpl jwtService;

    /**
     * Extracts the user email and expiry from the token and saves it to the revoked_tokens table.
     * Once revoked, the JwtAuthenticationFilter will reject this token even if it has not expired yet.
     * Failures are caught and logged so a bad token never crashes the logout flow.
     */
    @Override
    @Transactional
    public void revokeToken(String token) {
        try {
            String userEmail = jwtService.extractUsername(token); // extract who the token belongs to
            Date expiration = jwtService.extractClaim(token, Claims::getExpiration); // extract when it naturally expires

            LocalDateTime expiresAt = expiration.toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime(); // convert from java.util.Date to LocalDateTime for storage

            RevokedToken revokedToken = new RevokedToken();
            revokedToken.setToken(token);
            revokedToken.setUserEmail(userEmail);
            revokedToken.setExpiresAt(expiresAt); // stored so the cleanup job knows when to delete this row
            revokedTokenRepository.save(revokedToken);

            log.info("Token revoked for user: {}", userEmail);
        } catch (Exception e) {
            log.error("Failed to revoke token: {}", e.getMessage()); // log but never rethrow — bad token must not break logout
        }
    }

    /** Returns true if the given token has been explicitly revoked (i.e. the user has logged out). */
    @Override
    public boolean isTokenRevoked(String token) {
        return revokedTokenRepository.existsByToken(token); // simple existence check — no need to load the full entity
    }

    /** Runs daily at 2 AM to delete revoked tokens whose JWT expiry has already passed — keeps the table small. */
    @Transactional
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());
        revokedTokenRepository.deleteExpiredTokens(now); // removes all rows where expires_at < now
        log.info("Cleaned up expired revoked tokens at: {}", now);
    }
}
