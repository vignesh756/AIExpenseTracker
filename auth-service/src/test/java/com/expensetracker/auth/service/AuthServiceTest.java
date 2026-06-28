package com.expensetracker.auth.service;

import com.expensetracker.auth.document.UserDocument;
import com.expensetracker.auth.dto.request.LoginRequest;
import com.expensetracker.auth.dto.request.RegisterRequest;
import com.expensetracker.auth.exception.EmailAlreadyExistsException;
import com.expensetracker.auth.exception.InvalidCredentialsException;
import com.expensetracker.auth.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock TokenService tokenService;
    @Mock MongoOperations mongoOperations;

    AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
            userRepository, passwordEncoder, jwtService,
            tokenService, tokenService, mongoOperations, 7L, false
        );
    }

    @Test
    void register_duplicateEmail_throwsEmailAlreadyExistsException() {
        when(userRepository.existsByEmail("user@test.com")).thenReturn(true);

        assertThatThrownBy(() ->
            authService.register(new RegisterRequest("user@test.com", "Pass1234!"))
        ).isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_newEmail_savesUserWithLowercaseEmail() {
        when(userRepository.existsByEmail("user@test.com")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        UserDocument saved = new UserDocument();
        saved.setEmail("user@test.com");
        when(userRepository.save(any())).thenReturn(saved);

        var response = authService.register(new RegisterRequest("USER@test.com", "Pass1234!"));

        assertThat(response.email()).isEqualTo("user@test.com");
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentials() {
        UserDocument user = new UserDocument();
        user.setPasswordHash("hashed");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("user@test.com", "wrong"), mock(HttpServletResponse.class))
        ).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_unknownEmail_throwsInvalidCredentials() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            authService.login(new LoginRequest("noone@test.com", "Pass1!"), mock(HttpServletResponse.class))
        ).isInstanceOf(InvalidCredentialsException.class);
    }
}
