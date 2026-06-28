package com.expensetracker.expense.entity;

import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "expense_id", updatable = false, nullable = false)
    private UUID expenseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(name = "shop_name", nullable = false, length = 255)
    private String shopName;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private Category category;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 50)
    private PaymentMethod paymentMethod;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getExpenseId()             { return expenseId; }
    public User getUser()                  { return user; }
    public String getShopName()            { return shopName; }
    public Category getCategory()          { return category; }
    public BigDecimal getAmount()          { return amount; }
    public PaymentMethod getPaymentMethod(){ return paymentMethod; }
    public LocalDate getExpenseDate()      { return expenseDate; }
    public String getNotes()               { return notes; }
    public String getCurrency()            { return currency; }
    public Instant getCreatedAt()          { return createdAt; }
    public Instant getUpdatedAt()          { return updatedAt; }

    public void setUser(User user)                   { this.user = user; }
    public void setShopName(String shopName)         { this.shopName = shopName; }
    public void setCategory(Category category)       { this.category = category; }
    public void setAmount(BigDecimal amount)         { this.amount = amount; }
    public void setPaymentMethod(PaymentMethod pm)   { this.paymentMethod = pm; }
    public void setExpenseDate(LocalDate expenseDate){ this.expenseDate = expenseDate; }
    public void setNotes(String notes)               { this.notes = notes; }
    public void setCurrency(String currency)         { this.currency = currency; }
}
