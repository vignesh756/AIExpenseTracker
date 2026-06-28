package com.expensetracker.expense.dto.response;

import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ExpenseResponse(
        UUID expenseId,
        String shopName,
        Category category,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        LocalDate expenseDate,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {}
