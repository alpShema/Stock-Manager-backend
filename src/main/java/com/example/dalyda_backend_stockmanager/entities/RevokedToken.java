package com.example.dalyda_backend_stockmanager.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/** JPA entity storing revoked JWT tokens so the security filter can reject them even before they expire naturally. */
@Entity
@Table(name = "revoked_tokens")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RevokedToken {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false, unique = true, length = 1000)
    private String token;

    @Column(nullable = false)
    private String userEmail;

    @Column(nullable = false)
    private LocalDateTime revokedAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @PrePersist // auto-sets revokedAt to now before the first DB insert
    public void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (revokedAt == null) revokedAt = LocalDateTime.now();
    }
}
