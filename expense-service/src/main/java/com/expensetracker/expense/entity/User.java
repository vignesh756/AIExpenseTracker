package com.expensetracker.expense.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @Column(name = "user_id", updatable = false, nullable = false)
    private UUID userId;

    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    public User() {}

    public User(UUID userId) {
        this.userId = userId;
        this.createdAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
