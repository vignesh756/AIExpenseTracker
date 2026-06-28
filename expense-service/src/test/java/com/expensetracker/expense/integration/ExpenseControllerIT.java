package com.expensetracker.expense.integration;

import com.expensetracker.expense.security.JwksKeyProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ExpenseControllerIT {

    @Container
    @SuppressWarnings("resource")
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("expense_db")
            .withUsername("expense_user")
            .withPassword("expense_pass");

    @DynamicPropertySource
    static void postgresProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mvc;
    @MockBean  JwksKeyProvider jwksKeyProvider;

    private RSAPublicKey testPublicKey;
    private String validJwt;

    @BeforeEach
    void setUp() throws Exception {
        // Generate ephemeral RSA key pair for tests — avoids needing real auth-service
        var kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        var kp = kpg.generateKeyPair();
        testPublicKey = (RSAPublicKey) kp.getPublic();
        when(jwksKeyProvider.getPublicKey()).thenReturn(testPublicKey);

        // Build a minimal valid JWT signed with the test private key
        validJwt = io.jsonwebtoken.Jwts.builder()
            .subject(java.util.UUID.randomUUID().toString())
            .claim("roles", java.util.List.of("ROLE_USER"))
            .expiration(java.util.Date.from(java.time.Instant.now().plusSeconds(900)))
            .signWith(kp.getPrivate())
            .compact();
    }

    @Test
    void listExpenses_authenticated_returns200() throws Exception {
        mvc.perform(get("/api/v1/expenses")
                .header("Authorization", "Bearer " + validJwt))
            .andExpect(status().isOk());
    }

    @Test
    void listExpenses_noToken_returns401() throws Exception {
        mvc.perform(get("/api/v1/expenses"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void createExpense_validPayload_returns201() throws Exception {
        mvc.perform(post("/api/v1/expenses")
                .header("Authorization", "Bearer " + validJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Zomato",
                      "category": "FOOD",
                      "amount": "350.50",
                      "paymentMethod": "UPI_BANK",
                      "expenseDate": "2026-06-28"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.shopName").value("Zomato"));
    }

    @Test
    void createExpense_futureDate_returns400() throws Exception {
        mvc.perform(post("/api/v1/expenses")
                .header("Authorization", "Bearer " + validJwt)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "shopName": "Zomato",
                      "category": "FOOD",
                      "amount": "100",
                      "paymentMethod": "CASH",
                      "expenseDate": "2099-01-01"
                    }
                    """))
            .andExpect(status().isBadRequest());
    }
}
