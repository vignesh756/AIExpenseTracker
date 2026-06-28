package com.expensetracker.auth.service;

/**
 * Port for revoking refresh tokens. Extracted as an interface to allow
 * easy mocking in unit tests without needing to subclass the concrete TokenService.
 */
public interface TokenRevocationService {
    void revokeRefreshToken(String userId);
}
