package com.expensetracker.expense.service;

import com.expensetracker.expense.dto.request.ExpenseRequest;
import com.expensetracker.expense.entity.Expense;
import com.expensetracker.expense.entity.User;
import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;
import com.expensetracker.expense.exception.ResourceNotFoundException;
import com.expensetracker.expense.repository.ExpenseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock UserProvisioningService userProvisioningService;

    @InjectMocks ExpenseService expenseService;

    private ExpenseRequest sampleRequest() {
        return new ExpenseRequest(
            "Dmart", Category.GROCERY, BigDecimal.valueOf(500), PaymentMethod.UPI_BANK,
            LocalDate.now(), "Weekly groceries"
        );
    }

    @Test
    void create_provisionsUserAndSavesExpense() {
        UUID userId = UUID.randomUUID();
        User user = new User(userId);
        Expense saved = new Expense();
        saved.setUser(user);
        saved.setShopName("Dmart");
        saved.setAmount(BigDecimal.valueOf(500));
        saved.setCategory(Category.GROCERY);
        saved.setPaymentMethod(PaymentMethod.UPI_BANK);
        saved.setExpenseDate(LocalDate.now());

        when(userProvisioningService.provisionUser(userId)).thenReturn(user);
        when(expenseRepository.save(any())).thenReturn(saved);

        var response = expenseService.create(sampleRequest(), userId);

        assertThat(response.shopName()).isEqualTo("Dmart");
        verify(userProvisioningService).provisionUser(userId);
    }

    @Test
    void findById_wrongUser_throwsResourceNotFound() {
        UUID expenseId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.findById(expenseId, userId))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_ownedExpense_deletesSuccessfully() {
        UUID expenseId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Expense expense = new Expense();

        when(expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId))
            .thenReturn(Optional.of(expense));

        expenseService.delete(expenseId, userId);

        verify(expenseRepository).delete(expense);
    }
}
