package com.expensetracker.auth.validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyValidatorTest {

    private final PasswordPolicyValidator validator = new PasswordPolicyValidator();

    @ParameterizedTest
    @CsvSource({
        "Pass1234!,    true",
        "P@ssword1,    true",
        "short1!A,     true",
        "nouppercase1!,false",
        "NoDigit!,     false",
        "NoSpecial1,   false",
        "Sh0rt!,       false",   // < 8 chars
    })
    void validate(String password, boolean expected) {
        assertThat(validator.isValid(password.strip(), null)).isEqualTo(expected);
    }
}
