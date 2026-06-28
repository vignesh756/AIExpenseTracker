package com.expensetracker.auth.service;

import com.expensetracker.auth.document.UserDocument;
import com.expensetracker.auth.dto.request.LoginRequest;
import com.expensetracker.auth.dto.request.RegisterRequest;
import com.expensetracker.auth.dto.response.AuthResponse;
import com.expensetracker.auth.dto.response.RegisterResponse;
import com.expensetracker.auth.exception.EmailAlreadyExistsException;
import com.expensetracker.auth.exception.InvalidCredentialsException;
import com.expensetracker.auth.repository.UserRepository;
import com.expensetracker.auth.util.CookieUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenService tokenService;
    private final long refreshTokenExpiryDays;
    private final boolean secureCookie;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       TokenService tokenService,
                       @Value("${jwt.refresh-token-expiry-days:7}") long refreshTokenExpiryDays,
                       @Value("${server.ssl.enabled:false}") boolean secureCookie) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenService = tokenService;
        this.refreshTokenExpiryDays = refreshTokenExpiryDays;
        this.secureCookie = secureCookie;
    }

    public RegisterResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase().trim();
        log.debug("Register attempt for email: {}", maskEmail(email));

        if (userRepository.existsByEmail(email)) {
            log.warn("Registration rejected — email already exists: {}", maskEmail(email));
            throw new EmailAlreadyExistsException(email);
        }

        UserDocument user = new UserDocument();
        user.setId(UUID.randomUUID().toString());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoles(List.of("ROLE_USER"));
        user.setActive(true);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());

        userRepository.save(user);
        log.info("User registered successfully: userId={}, email={}", user.getId(), maskEmail(email));

        return new RegisterResponse(user.getId(), user.getEmail());
    }

    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        String email = request.email().toLowerCase().trim();
        log.debug("Login attempt for email: {}", maskEmail(email));

        UserDocument user = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    log.warn("Login failed — email not found: {}", maskEmail(email));
                    throw new InvalidCredentialsException();
                });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login failed — invalid password for userId={}", user.getId());
            throw new InvalidCredentialsException();
        }

        String accessToken     = jwtService.generateAccessToken(user);
        String rawRefreshToken = tokenService.createAndStoreRefreshToken(user.getId());

        long maxAge = refreshTokenExpiryDays * 24 * 60 * 60;
        response.addHeader(HttpHeaders.SET_COOKIE,
                CookieUtil.buildRefreshCookie(rawRefreshToken, maxAge, secureCookie).toString());

        log.info("Login successful: userId={}, email={}", user.getId(), maskEmail(email));
        return new AuthResponse(accessToken);
    }

    public AuthResponse refresh(String rawRefreshToken, HttpServletResponse response) {
        log.debug("Token refresh requested");

        String newRawToken = UUID.randomUUID().toString();
        UserDocument user = tokenService.rotateRefreshToken(rawRefreshToken, newRawToken);

        String newAccessToken = jwtService.generateAccessToken(user);

        long maxAge = refreshTokenExpiryDays * 24 * 60 * 60;
        response.addHeader(HttpHeaders.SET_COOKIE,
                CookieUtil.buildRefreshCookie(newRawToken, maxAge, secureCookie).toString());

        log.info("Token refreshed successfully: userId={}", user.getId());
        return new AuthResponse(newAccessToken);
    }

    public void logout(String userId, HttpServletResponse response) {
        log.debug("Logout requested: userId={}", userId);
        tokenService.revokeRefreshToken(userId);
        response.addHeader(HttpHeaders.SET_COOKIE,
                CookieUtil.clearRefreshCookie(secureCookie).toString());
        log.info("User logged out: userId={}", userId);
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int at = email.indexOf('@');
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }
}
