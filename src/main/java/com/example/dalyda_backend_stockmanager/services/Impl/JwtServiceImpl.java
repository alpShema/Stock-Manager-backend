package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.entities.Users;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Handles JWT creation, parsing, and validation using an HMAC-SHA signing key loaded from application config. */
@Service
public class JwtServiceImpl {

    @Value("${jwt.secret}")
    private String secretKey; // Base64-encoded HMAC-SHA key injected from application.properties / environment

    @Value("${jwt.expiration}")
    private long jwtExpirationMillis; // token lifetime in milliseconds (e.g. 86400000 = 24 hours)

    /** Validates on startup that the JWT secret is configured; throws if the property is blank or missing. */
    @PostConstruct
    void validateJwtConfig() {
        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("JWT secret is required. Set JWT_SECRET in your environment.");
        }
    }

    /** Extracts the username (subject claim) from a JWT token. */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject); // subject holds the user's email
    }

    /** Extracts a single claim from a JWT token by applying the given resolver function to the full claims set. */
    public <T> T extractClaim(String token, Function<Claims, T> claimResolver) {
        final Claims claims = extractAllClaims(token); // parse and verify the token first
        return claimResolver.apply(claims); // then extract the specific claim the caller requested
    }

    /** Generates a signed JWT for the given user, including their role, firstName, and lastName as claims. */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        userDetails.getAuthorities().stream()
                .findFirst()
                .ifPresent(a -> claims.put("role", a.getAuthority()));
        if (userDetails instanceof Users u) {
            claims.put("firstName", u.getFirstname());
            claims.put("lastName", u.getLastname());
        }
        return generateToken(claims, userDetails);
    }

    /** Generates a signed JWT with additional custom claims, using the configured secret key and expiry duration. */
    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return Jwts.builder()
                .claims(extraClaims)
                .subject(userDetails.getUsername()) // email stored as the subject claim
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + jwtExpirationMillis)) // absolute expiry timestamp
                .signWith(getSignInKey()) // sign with HMAC-SHA using the configured secret
                .compact();
    }

    /** Returns true if the token's subject matches the given user and the token has not yet expired. */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token); // both conditions must hold
    }

    /** Returns true if the token's expiration date is before the current time. */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /** Extracts the expiration date claim from the token. */
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /** Parses and verifies the token signature, returning the full claims payload. Throws on tampered or malformed tokens. */
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSignInKey()) // reject any token not signed with our key
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Decodes the Base64-encoded secret and builds the HMAC-SHA signing key used for token signing and verification. */
    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey); // secret must be Base64-encoded in config
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
