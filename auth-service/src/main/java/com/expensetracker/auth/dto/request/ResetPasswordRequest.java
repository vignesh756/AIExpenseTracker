package com.expensetracker.auth.dto.request;

import com.expensetracker.auth.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is required")
        String token,

        @ValidPassword
        String newPassword
) {}
