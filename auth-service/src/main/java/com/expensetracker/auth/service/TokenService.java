package com.expensetracker.auth.service;

import com.expensetracker.auth.document.RefreshTokenEmbedded;
import com.expensetracker.auth.document.UserDocument;
import com.expensetracker.auth.exception.InvalidTokenException;
import com.mongodb.client.result.UpdateResult;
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
public class TokenService implements TokenRevocationService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final long refreshTokenExpiryDays;

    public TokenService(MongoTemplate mongoTemplate,
                        PasswordEncoder passwordEncoder,
                        @Value("${jwt.refresh-token-expiry-days:7}") long refreshTokenExpiryDays) {
        this.mongoTemplate = mongoTemplate;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenExpiryDays = refreshTokenExpiryDays;
    }

    public String createAndStoreRefreshToken(String userId) {
        log.debug("Creating refresh token for userId={}", userId);
        String rawToken = UUID.randomUUID().toString();
        String tokenHash = passwordEncoder.encode(rawToken);
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(refreshTokenExpiryDays * 24 * 60 * 60);

        RefreshTokenEmbedded embedded = new RefreshTokenEmbedded(tokenHash, expiry, now);

        Query  query  = new Query(Criteria.where("_id").is(userId));
        Update update = new Update().set("refreshToken", embedded).set("updatedAt", now);
        mongoTemplate.updateFirst(query, update, UserDocument.class);

        log.debug("Refresh token stored for userId={}, expiresAt={}", userId, expiry);
        return rawToken;
    }

    public UserDocument rotateRefreshToken(String rawToken, String newRawToken) {
        log.debug("Rotating refresh token");
        Instant now = Instant.now();

        UserDocument user = findUserByRawToken(rawToken);
        log.debug("Refresh token matched for userId={}", user.getId());

        String newHash   = passwordEncoder.encode(newRawToken);
        Instant newExpiry = now.plusSeconds(refreshTokenExpiryDays * 24 * 60 * 60);
        RefreshTokenEmbedded newEmbedded = new RefreshTokenEmbedded(newHash, newExpiry, now);

        Query  query  = new Query(Criteria.where("_id").is(user.getId()));
        Update update = new Update().set("refreshToken", newEmbedded).set("updatedAt", now);

        UpdateResult result = mongoTemplate.updateFirst(query, update, UserDocument.class);
        if (result.getModifiedCount() == 0) {
            log.error("Refresh token rotation failed — no document updated for userId={}", user.getId());
            throw new InvalidTokenException("Refresh token rotation failed");
        }

        log.debug("Refresh token rotated for userId={}", user.getId());
        return user;
    }

    public UserDocument findUserByRawToken(String rawToken) {
        log.debug("Looking up user by refresh token (BCrypt scan)");
        Query query = new Query(Criteria.where("refreshToken").ne(null)
                .and("refreshToken.expiresAt").gt(Instant.now()));

        return mongoTemplate.find(query, UserDocument.class).stream()
                .filter(u -> passwordEncoder.matches(rawToken, u.getRefreshToken().getTokenHash()))
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("Refresh token not found or expired during lookup");
                    return new InvalidTokenException("Refresh token is invalid or expired");
                });
    }

    public void revokeRefreshToken(String userId) {
        log.debug("Revoking refresh token for userId={}", userId);
        Query  query  = new Query(Criteria.where("_id").is(userId));
        Update update = new Update().set("refreshToken", null).set("updatedAt", Instant.now());
        UpdateResult result = mongoTemplate.updateFirst(query, update, UserDocument.class);
        if (result.getModifiedCount() == 0) {
            log.warn("Refresh token revocation matched no document for userId={}", userId);
        } else {
            log.debug("Refresh token revoked for userId={}", userId);
        }
    }
}
