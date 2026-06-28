package com.expensetracker.expense.repository;

import com.expensetracker.expense.entity.Expense;
import com.expensetracker.expense.enums.Category;
import com.expensetracker.expense.enums.PaymentMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    // Ownership enforced at query level — returns empty if expense belongs to different user
    Optional<Expense> findByExpenseIdAndUserUserId(UUID expenseId, UUID userId);

    @Query("""
            SELECT e FROM Expense e
            WHERE e.user.userId = :userId
              AND (:category IS NULL OR e.category = :category)
              AND (:paymentMethod IS NULL OR e.paymentMethod = :paymentMethod)
              AND (:fromDate IS NULL OR e.expenseDate >= :fromDate)
              AND (:toDate IS NULL OR e.expenseDate <= :toDate)
            """)
    Page<Expense> findAllFiltered(
            @Param("userId")        UUID userId,
            @Param("category")      Category category,
            @Param("paymentMethod") PaymentMethod paymentMethod,
            @Param("fromDate")      LocalDate fromDate,
            @Param("toDate")        LocalDate toDate,
            Pageable pageable
    );
}
