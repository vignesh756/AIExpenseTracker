package com.expensetracker.auth.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PasswordPolicyValidator implements ConstraintValidator<ValidPassword, String> {

    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern DIGIT     = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL   = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]");

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) return false;

        List<String> violations = new ArrayList<>();

        if (password.length() < 8)   violations.add("minimum 8 characters required");
        if (password.length() > 72)  violations.add("maximum 72 characters allowed");
        if (!UPPERCASE.matcher(password).find()) violations.add("one uppercase letter required");
        if (!DIGIT.matcher(password).find())     violations.add("one digit required");
        if (!SPECIAL.matcher(password).find())   violations.add("one special character required");

        if (!violations.isEmpty()) {
            if (context != null) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(String.join("; ", violations))
                       .addConstraintViolation();
            }
            return false;
        }
        return true;
    }
}
