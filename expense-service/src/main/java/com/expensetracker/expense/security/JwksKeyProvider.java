package com.expensetracker.expense.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Component
public class JwksKeyProvider {

    private static final Logger log = LoggerFactory.getLogger(JwksKeyProvider.class);

    private final String jwksUri;
    private final long cacheHours;
    private final RestTemplate restTemplate;

    private RSAPublicKey cachedKey;
    private Instant fetchedAt;

    public JwksKeyProvider(
            @Value("${auth.jwks-uri}") String jwksUri,
            @Value("${auth.jwks-cache-hours:1}") long cacheHours) {
        this.jwksUri = jwksUri;
        this.cacheHours = cacheHours;
        this.restTemplate = new RestTemplate();
    }

    public RSAPublicKey getPublicKey() {
        if (cachedKey == null || isCacheExpired()) {
            cachedKey = fetchPublicKey();
            fetchedAt = Instant.now();
            log.info("JWKS public key refreshed from {}", jwksUri);
        }
        return cachedKey;
    }

    public void invalidateCache() {
        cachedKey = null;
        fetchedAt = null;
    }

    private boolean isCacheExpired() {
        return fetchedAt == null ||
               Instant.now().isAfter(fetchedAt.plus(cacheHours, ChronoUnit.HOURS));
    }

    @SuppressWarnings("unchecked")
    private RSAPublicKey fetchPublicKey() {
        try {
            Map<String, Object> jwks = restTemplate.getForObject(jwksUri, Map.class);
            List<Map<String, Object>> keys = (List<Map<String, Object>>) jwks.get("keys");
            Map<String, Object> key = keys.get(0);

            byte[] nBytes = Base64.getUrlDecoder().decode((String) key.get("n"));
            byte[] eBytes = Base64.getUrlDecoder().decode((String) key.get("e"));

            BigInteger modulus  = new BigInteger(1, nBytes);
            BigInteger exponent = new BigInteger(1, eBytes);

            KeyFactory kf = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) kf.generatePublic(new RSAPublicKeySpec(modulus, exponent));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to fetch JWKS from " + jwksUri, e);
        }
    }
}
