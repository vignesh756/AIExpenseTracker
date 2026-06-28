package com.expensetracker.auth.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "users")
public class UserDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;

    private List<String> roles;

    private boolean isActive;

    private RefreshTokenEmbedded refreshToken;

    private PasswordResetTokenEmbedded passwordResetToken;

    private Instant createdAt;
    private Instant updatedAt;

    public UserDocument() {}

    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public List<String> getRoles() { return roles; }
    public boolean isActive() { return isActive; }
    public RefreshTokenEmbedded getRefreshToken() { return refreshToken; }
    public PasswordResetTokenEmbedded getPasswordResetToken() { return passwordResetToken; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setId(String id) { this.id = id; }
    public void setEmail(String email) { this.email = email; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public void setActive(boolean active) { isActive = active; }
    public void setRefreshToken(RefreshTokenEmbedded refreshToken) { this.refreshToken = refreshToken; }
    public void setPasswordResetToken(PasswordResetTokenEmbedded passwordResetToken) { this.passwordResetToken = passwordResetToken; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
