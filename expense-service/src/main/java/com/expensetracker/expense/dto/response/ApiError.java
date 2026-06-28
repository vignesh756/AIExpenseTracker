package com.expensetracker.expense.dto.response;

import java.time.Instant;

public record ApiError(Instant timestamp, int status, String code, String message, String path) {}
