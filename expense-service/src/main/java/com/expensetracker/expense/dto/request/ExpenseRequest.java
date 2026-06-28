package com.expensetracker.expense.dto.request;

import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
        @NotBlank(message = "Shop name is required")
        @Size(max = 255, message = "Shop name must not exceed 255 characters")
        String shopName,

        @NotNull(message = "Category is required")
        Category category,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Amount must have at most 10 integer and 2 decimal digits")
        BigDecimal amount,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @NotNull(message = "Expense date is required")
        @PastOrPresent(message = "Expense date cannot be in the future")
        LocalDate expenseDate,

        @Size(max = 1000, message = "Notes must not exceed 1000 characters")
        String notes
) {}
