package com.expensetracker.auth.service;

import com.expensetracker.auth.document.UserDocument;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey  publicKey;
    private final long accessTokenExpiryMs;

    public JwtService(
            @Value("${jwt.private-key:}") String privateKeyPem,
            @Value("${jwt.public-key:}")  String publicKeyPem,
            @Value("${jwt.access-token-expiry-minutes:15}") long expiryMinutes) throws Exception {

        this.accessTokenExpiryMs = expiryMinutes * 60 * 1000;

        if (privateKeyPem.isBlank() || publicKeyPem.isBlank()) {
            // Dev mode: generate an in-memory key pair — no configuration needed
            log.warn("JWT keys not configured — generating ephemeral RSA key pair for development. " +
                     "Set JWT_PRIVATE_KEY_PEM and JWT_PUBLIC_KEY_PEM for production.");
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            KeyPair kp = kpg.generateKeyPair();
            this.privateKey = (RSAPrivateKey) kp.getPrivate();
            this.publicKey  = (RSAPublicKey)  kp.getPublic();
        } else {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            byte[] privBytes = Base64.getDecoder().decode(stripPem(privateKeyPem));
            byte[] pubBytes  = Base64.getDecoder().decode(stripPem(publicKeyPem));
            this.privateKey = (RSAPrivateKey) kf.generatePrivate(new PKCS8EncodedKeySpec(privBytes));
            this.publicKey  = (RSAPublicKey)  kf.generatePublic(new X509EncodedKeySpec(pubBytes));
        }
    }

    public String generateAccessToken(UserDocument user) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiryMs);

        return Jwts.builder()
                .subject(user.getId())
                .claim("email", user.getEmail())
                .claim("roles", user.getRoles())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(privateKey)
                .compact();
    }

    public Map<String, Object> getPublicKeyAsJwks() {
        String n = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(publicKey.getModulus().toByteArray());
        String e = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(publicKey.getPublicExponent().toByteArray());

        return Map.of("keys", List.of(Map.of(
                "kty", "RSA",
                "use", "sig",
                "alg", "RS256",
                "kid", "expense-tracker-key-1",
                "n", n,
                "e", e
        )));
    }

    private String stripPem(String pem) {
        return pem.replaceAll("-----BEGIN (.*)-----", "")
                  .replaceAll("-----END (.*)-----", "")
                  .replaceAll("\\s", "");
    }
}
