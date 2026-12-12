package com.resumescreening.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_sessions")
public class UserSession {
    @Id
    @Column(name = "token_hash", length = 64)
    private String tokenHash;
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected UserSession() {
    }

    public UserSession(String tokenHash, AppUser user, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.user = user;
        this.expiresAt = expiresAt;
    }

    public AppUser getUser() { return user; }
    public Instant getExpiresAt() { return expiresAt; }
}
