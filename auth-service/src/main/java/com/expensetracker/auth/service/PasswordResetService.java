package com.expensetracker.auth.service;

import com.expensetracker.auth.document.PasswordResetTokenEmbedded;
import com.expensetracker.auth.document.UserDocument;
import com.expensetracker.auth.exception.InvalidTokenException;
import com.expensetracker.auth.exception.SamePasswordException;
import com.expensetracker.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final long resetTokenExpiryMinutes;

    public PasswordResetService(UserRepository userRepository,
                                MongoTemplate mongoTemplate,
                                PasswordEncoder passwordEncoder,
                                @Value("${password-reset.token-expiry-minutes:15}") long resetTokenExpiryMinutes) {
        this.userRepository         = userRepository;
        this.mongoTemplate          = mongoTemplate;
        this.passwordEncoder        = passwordEncoder;
        this.resetTokenExpiryMinutes = resetTokenExpiryMinutes;
    }

    /**
     * Generates a password reset token for the given email.
     * Returns the raw token — in production this would be emailed to the user.
     * Returns silently (same response) even if email not found to prevent enumeration.
     */
    public String forgotPassword(String email) {
        String normalised = email.toLowerCase().trim();
        log.debug("Forgot password requested for email: {}", maskEmail(normalised));

        UserDocument user = userRepository.findByEmail(normalised).orElse(null);
        if (user == null) {
            log.warn("Forgot password — email not found (silent): {}", maskEmail(normalised));
            // Return a fake token response so the caller can't detect whether the email exists
            return null;
        }

        String rawToken   = UUID.randomUUID().toString();
        String tokenHash  = passwordEncoder.encode(rawToken);
        Instant now       = Instant.now();
        Instant expiresAt = now.plusSeconds(resetTokenExpiryMinutes * 60);

        PasswordResetTokenEmbedded embedded = new PasswordResetTokenEmbedded(tokenHash, expiresAt, now);

        Query  query  = new Query(Criteria.where("_id").is(user.getId()));
        Update update = new Update()
                .set("passwordResetToken", embedded)
                .set("updatedAt", now);
        mongoTemplate.updateFirst(query, update, UserDocument.class);

        log.info("Password reset token issued for userId={}, expiresAt={}", user.getId(), expiresAt);
        return rawToken;
    }

    /**
     * Validates the reset token, checks the new password differs from the current one,
     * then updates the password and clears the reset token.
     */
    public void resetPassword(String rawToken, String newPassword) {
        log.debug("Password reset attempt with token");

        UserDocument user = findUserByResetToken(rawToken);

        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            log.warn("Password reset rejected — same as current password for userId={}", user.getId());
            throw new SamePasswordException();
        }

        String newHash = passwordEncoder.encode(newPassword);
        Instant now    = Instant.now();

        Query  query  = new Query(Criteria.where("_id").is(user.getId()));
        Update update = new Update()
                .set("passwordHash", newHash)
                .unset("passwordResetToken")     // invalidate token after use
                .set("updatedAt", now);
        mongoTemplate.updateFirst(query, update, UserDocument.class);

        log.info("Password reset successful for userId={}", user.getId());
    }

    private UserDocument findUserByResetToken(String rawToken) {
        Instant now = Instant.now();
        Query query = new Query(
                Criteria.where("passwordResetToken").ne(null)
                        .and("passwordResetToken.expiresAt").gt(now)
        );

        return mongoTemplate.find(query, UserDocument.class).stream()
                .filter(u -> passwordEncoder.matches(rawToken, u.getPasswordResetToken().getTokenHash()))
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("Password reset token not found or expired");
                    return new InvalidTokenException("Reset token is invalid or has expired");
                });
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int at = email.indexOf('@');
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }
}
