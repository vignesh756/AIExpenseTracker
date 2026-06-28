package com.expensetracker.expense.controller;

import com.expensetracker.expense.dto.request.ExpenseRequest;
import com.expensetracker.expense.dto.response.ExpenseResponse;
import com.expensetracker.expense.dto.response.PagedResponse;
import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;
import com.expensetracker.expense.security.SecurityUtils;
import com.expensetracker.expense.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/expenses")
@PreAuthorize("isAuthenticated()")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody ExpenseRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        ExpenseResponse result = expenseService.create(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("data", result));
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ExpenseResponse>> list(
            @RequestParam(name = "category", required = false) Category category,
            @RequestParam(name = "paymentMethod", required = false) PaymentMethod paymentMethod,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(expenseService.findAll(userId, category, paymentMethod, from, to, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable UUID id) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(Map.of("data", expenseService.findById(id, userId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable UUID id,
                                                       @Valid @RequestBody ExpenseRequest request) {
        UUID userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(Map.of("data", expenseService.update(id, request, userId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        UUID userId = SecurityUtils.getCurrentUserId();
        expenseService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }
}
