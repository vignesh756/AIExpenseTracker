package com.expensetracker.expense.service;

import com.expensetracker.expense.dto.request.ExpenseRequest;
import com.expensetracker.expense.dto.response.ExpenseResponse;
import com.expensetracker.expense.dto.response.PagedResponse;
import com.expensetracker.expense.entity.Expense;
import com.expensetracker.expense.entity.User;
import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;
import com.expensetracker.expense.exception.ResourceNotFoundException;
import com.expensetracker.expense.repository.ExpenseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ExpenseService {

    private static final Logger log = LoggerFactory.getLogger(ExpenseService.class);

    private final ExpenseRepository expenseRepository;
    private final UserProvisioningService userProvisioningService;

    public ExpenseService(ExpenseRepository expenseRepository,
                          UserProvisioningService userProvisioningService) {
        this.expenseRepository = expenseRepository;
        this.userProvisioningService = userProvisioningService;
    }

    @Transactional
    public ExpenseResponse create(ExpenseRequest request, UUID userId) {
        log.debug("Creating expense: userId={}, category={}, amount={}", userId, request.category(), request.amount());

        User user = userProvisioningService.provisionUser(userId);
        Expense expense = mapToEntity(request, user);
        Expense saved = expenseRepository.save(expense);

        log.info("Expense created: expenseId={}, userId={}, category={}, amount={}",
                saved.getExpenseId(), userId, saved.getCategory(), saved.getAmount());
        return toResponse(saved);
    }

    public PagedResponse<ExpenseResponse> findAll(UUID userId, Category category,
                                                   PaymentMethod paymentMethod,
                                                   LocalDate fromDate, LocalDate toDate,
                                                   int page, int size) {
        log.debug("Listing expenses: userId={}, category={}, paymentMethod={}, from={}, to={}, page={}, size={}",
                userId, category, paymentMethod, fromDate, toDate, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "expenseDate"));
        Page<Expense> result = expenseRepository.findAllFiltered(
                userId, category, paymentMethod, fromDate, toDate, pageable);

        log.debug("Expense list result: userId={}, totalElements={}, totalPages={}",
                userId, result.getTotalElements(), result.getTotalPages());

        return new PagedResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                new PagedResponse.PageMeta(result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.getTotalPages())
        );
    }

    public ExpenseResponse findById(UUID expenseId, UUID userId) {
        log.debug("Fetching expense: expenseId={}, userId={}", expenseId, userId);
        return toResponse(findOwnedExpense(expenseId, userId));
    }

    @Transactional
    public ExpenseResponse update(UUID expenseId, ExpenseRequest request, UUID userId) {
        log.debug("Updating expense: expenseId={}, userId={}", expenseId, userId);

        Expense expense = findOwnedExpense(expenseId, userId);
        applyUpdate(expense, request);
        Expense saved = expenseRepository.save(expense);

        log.info("Expense updated: expenseId={}, userId={}, category={}, amount={}",
                expenseId, userId, saved.getCategory(), saved.getAmount());
        return toResponse(saved);
    }

    @Transactional
    public void delete(UUID expenseId, UUID userId) {
        log.debug("Deleting expense: expenseId={}, userId={}", expenseId, userId);
        Expense expense = findOwnedExpense(expenseId, userId);
        expenseRepository.delete(expense);
        log.info("Expense deleted: expenseId={}, userId={}", expenseId, userId);
    }

    // Returns 404 whether the expense doesn't exist OR belongs to another user.
    // Prevents resource enumeration — callers learn nothing about other users' IDs.
    private Expense findOwnedExpense(UUID expenseId, UUID userId) {
        return expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId)
                .orElseThrow(() -> {
                    log.warn("Expense not found or not owned: expenseId={}, userId={}", expenseId, userId);
                    return new ResourceNotFoundException("Expense not found");
                });
    }

    private Expense mapToEntity(ExpenseRequest request, User user) {
        Expense expense = new Expense();
        expense.setUser(user);
        applyUpdate(expense, request);
        return expense;
    }

    private void applyUpdate(Expense expense, ExpenseRequest request) {
        expense.setShopName(request.shopName().trim());
        expense.setCategory(request.category());
        expense.setAmount(request.amount());
        expense.setPaymentMethod(request.paymentMethod());
        expense.setExpenseDate(request.expenseDate());
        expense.setNotes(request.notes());
    }

    private ExpenseResponse toResponse(Expense expense) {
        return new ExpenseResponse(
                expense.getExpenseId(),
                expense.getShopName(),
                expense.getCategory(),
                expense.getAmount(),
                expense.getPaymentMethod(),
                expense.getExpenseDate(),
                expense.getNotes(),
                expense.getCreatedAt(),
                expense.getUpdatedAt()
        );
    }
}
