package com.expensetracker.auth.document;

import java.time.Instant;

public class PasswordResetTokenEmbedded {

    private String tokenHash;
    private Instant expiresAt;
    private Instant issuedAt;

    public PasswordResetTokenEmbedded() {}

    public PasswordResetTokenEmbedded(String tokenHash, Instant expiresAt, Instant issuedAt) {
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.issuedAt  = issuedAt;
    }

    public String getTokenHash()  { return tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getIssuedAt()  { return issuedAt; }

    public void setTokenHash(String tokenHash)   { this.tokenHash = tokenHash; }
    public void setExpiresAt(Instant expiresAt)  { this.expiresAt = expiresAt; }
    public void setIssuedAt(Instant issuedAt)    { this.issuedAt = issuedAt; }
}
