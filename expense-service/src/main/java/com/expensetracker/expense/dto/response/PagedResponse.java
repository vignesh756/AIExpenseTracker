package com.expensetracker.expense.dto.response;

import java.util.List;

public record PagedResponse<T>(
        List<T> data,
        PageMeta meta
) {
    public record PageMeta(int page, int size, long totalElements, int totalPages) {}
}
