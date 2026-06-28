package com.expensetracker.auth.service;

import com.expensetracker.auth.document.UserDocument;
import com.expensetracker.auth.exception.InvalidCredentialsException;
import com.expensetracker.auth.exception.InvalidCurrentPasswordException;
import com.expensetracker.auth.exception.SamePasswordException;
import com.expensetracker.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChangePasswordServiceTest {

    private static final Logger log = LoggerFactory.getLogger(ChangePasswordServiceTest.class);

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock MongoOperations mongoOperations;
    @Mock TokenRevocationService tokenRevoker;

    // JwtService and TokenService are concrete classes; we pass null since changePassword
    // does not exercise any of their code paths.
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                passwordEncoder,
                null,         // JwtService — not used by changePassword
                null,         // TokenService — not used by changePassword
                tokenRevoker,
                mongoOperations,
                7L,
                false
        );
    }

    @Test
    void changePassword_userNotFound_throwsInvalidCredentials() {
        when(userRepository.findById("user-123")).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            authService.changePassword("user-123", "oldPass1!", "newPass1!")
        ).isInstanceOf(InvalidCredentialsException.class);

        verify(mongoOperations, never()).updateFirst(any(), any(), eq(UserDocument.class));
    }

    @Test
    void changePassword_wrongCurrentPassword_throwsInvalidCurrentPassword() {
        UserDocument user = new UserDocument();
        user.setId("user-123");
        user.setPasswordHash("hashed-old");

        when(userRepository.findById("user-123")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass1!", "hashed-old")).thenReturn(false);

        assertThatThrownBy(() ->
            authService.changePassword("user-123", "wrongPass1!", "newPass1!")
        ).isInstanceOf(InvalidCurrentPasswordException.class);

        verify(mongoOperations, never()).updateFirst(any(), any(), eq(UserDocument.class));
    }

    @Test
    void changePassword_sameAsCurrentPassword_throwsSamePassword() {
        UserDocument user = new UserDocument();
        user.setId("user-123");
        user.setPasswordHash("hashed-old");

        when(userRepository.findById("user-123")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("samePass1!", "hashed-old")).thenReturn(true);

        assertThatThrownBy(() ->
            authService.changePassword("user-123", "samePass1!", "samePass1!")
        ).isInstanceOf(SamePasswordException.class);

        verify(mongoOperations, never()).updateFirst(any(), any(), eq(UserDocument.class));
    }

    @Test
    void changePassword_validChange_updatesHashAndRevokesToken() {
        UserDocument user = new UserDocument();
        user.setId("user-123");
        user.setPasswordHash("hashed-old");

        when(userRepository.findById("user-123")).thenReturn(Optional.of(user));
        // currentPassword matches stored hash
        when(passwordEncoder.matches("oldPass1!", "hashed-old")).thenReturn(true);
        // newPassword does NOT match stored hash (it is different)
        when(passwordEncoder.matches("newPass1!", "hashed-old")).thenReturn(false);
        when(passwordEncoder.encode("newPass1!")).thenReturn("hashed-new");

        authService.changePassword("user-123", "oldPass1!", "newPass1!");

        verify(mongoOperations).updateFirst(any(), any(), eq(UserDocument.class));
        verify(tokenRevoker).revokeRefreshToken("user-123");
    }
}
