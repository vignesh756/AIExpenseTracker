# Skill: Testing

Standards and patterns for the AI Personal Expense Tracker test suite.

---

## Test Pyramid

| Layer | Tool | Speed | Target |
|-------|------|-------|--------|
| Unit (Java) | JUnit 5 + Mockito | Fast (<1s) | Service logic, validators |
| Integration (Java) | Spring Boot Test + Testcontainers | Medium (10-30s) | One IT class per controller |
| Unit (TypeScript) | Vitest | Fast (<1s) | Zod schemas, hooks |
| Coverage floor | JaCoCo (Java) / v8 (TS) | — | 80% line coverage |

---

## Java Unit Test Pattern

```java
@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock UserProvisioningService userProvisioningService;

    @InjectMocks ExpenseService expenseService;

    @Test
    void findById_wrongUser_throwsResourceNotFound() {
        UUID expenseId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.findById(expenseId, userId))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_ownedExpense_deletesSuccessfully() {
        UUID expenseId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Expense expense = new Expense();

        when(expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId))
            .thenReturn(Optional.of(expense));

        expenseService.delete(expenseId, userId);

        verify(expenseRepository).delete(expense);
    }
}
```

**Naming:** `{method}_{condition}_{expectedOutcome}`
- `findById_wrongUser_throwsResourceNotFound`
- `create_validRequest_savesAndReturnsResponse`
- `login_unknownEmail_throwsInvalidCredentials`

---

## Java Integration Test Pattern (Testcontainers)

```java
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
    @MockBean  JwksKeyProvider jwksKeyProvider;  // Mock JWKS — no real auth-service needed

    @BeforeEach
    void setUp() throws Exception {
        // Generate test RSA key pair and build a valid JWT for tests
        var kp = KeyPairGenerator.getInstance("RSA");
        kp.initialize(2048);
        var keyPair = kp.generateKeyPair();
        when(jwksKeyProvider.getPublicKey()).thenReturn((RSAPublicKey) keyPair.getPublic());
        // Build validJwt signed with keyPair.getPrivate()
    }

    @Test
    void listExpenses_noToken_returns401() throws Exception {
        mvc.perform(get("/api/v1/expenses"))
            .andExpect(status().isUnauthorized());
    }
}
```

**MongoDB integration test** — same pattern with `MongoDBContainer`:
```java
@Container
static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

@DynamicPropertySource
static void mongoProps(DynamicPropertyRegistry registry) {
    registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
}
```

---

## TypeScript Unit Tests (Vitest)

```typescript
// Schema tests — validate Zod rules match backend constraints
describe('expenseSchema', () => {
  const valid = {
    shopName: 'Dmart', category: 'GROCERY', amount: '500.00',
    paymentMethod: 'UPI_BANK', expenseDate: '2026-06-28',
  }

  it('passes for a complete valid payload', () => {
    expect(expenseSchema.safeParse(valid).success).toBe(true)
  })

  it('fails when amount has more than 2 decimal places', () => {
    expect(expenseSchema.safeParse({ ...valid, amount: '10.123' }).success).toBe(false)
  })

  it('fails for a future date', () => {
    expect(expenseSchema.safeParse({ ...valid, expenseDate: '2099-01-01' }).success).toBe(false)
  })
})
```

---

## Validator Unit Test (Parameterized)

```java
@ParameterizedTest
@CsvSource({
    "Pass1234!,    true",
    "NoDigit!,     false",
    "nouppercase1!,false",
    "NoSpecial1,   false",
    "Sh0rt!,       false",   // < 8 chars
})
void validate(String password, boolean expected) {
    assertThat(validator.isValid(password.strip(), null)).isEqualTo(expected);
}
```

---

## Existing Test Coverage

| File | Type | What It Tests |
|------|------|--------------|
| `AuthServiceTest` | Unit | register, login, duplicate email, wrong password |
| `PasswordPolicyValidatorTest` | Unit | All password rule combinations (parameterized) |
| `AuthControllerIT` | Integration | Register 201, weak password 400, duplicate 409, bad login 401 |
| `ExpenseServiceTest` | Unit | Create, findById ownership, delete ownership |
| `ExpenseControllerIT` | Integration | Auth required, valid create 201, future date 400 |
| `authSchemas.test.ts` | TS Unit | Zod password policy, email, password match |
| `expenseSchema.test.ts` | TS Unit | Amount decimals, future date, invalid category |

---

## Gaps to Fill (Priority Order)

| Missing Test | Class | Why Important |
|---|---|---|
| `TokenServiceTest` | `TokenService` | Refresh token rotation — BCrypt match + atomic upsert |
| `JwtServiceTest` | `JwtService` | Claims (sub, email, roles), expiry, ephemeral key gen |
| `GlobalExceptionHandlerTest` | Both services | Each HTTP status mapping (400, 401, 404, 409, 500) |
| `UserProvisioningServiceTest` | `UserProvisioningService` | Upsert idempotency — create vs skip if exists |
| `JwksKeyProviderTest` | `JwksKeyProvider` | Cache hit/miss, fetch failure throws IllegalStateException |
| `CookieUtilTest` | `CookieUtil` | httpOnly, SameSite=Strict, correct Path, maxAge=0 for clear |

---

## Coverage Configuration

### Java (pom.xml — parent)
```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <executions>
        <execution><goals><goal>prepare-agent</goal></goals></execution>
        <execution>
            <id>check</id>
            <goals><goal>check</goal></goals>
            <configuration>
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

### TypeScript (vitest.config.ts)
```typescript
coverage: {
  provider: 'v8',
  thresholds: { lines: 80, functions: 75, branches: 70 },
  exclude: ['**/mocks/**', '**/*.d.ts', '**/types/**', '**/main.tsx'],
}
```

---

## Common Pitfalls

| Pitfall | Fix |
|---------|-----|
| Auth-service IT fails — no real JWKS | `@MockBean JwksKeyProvider` with test RSA key |
| MongoDB IT — Testcontainers URI format | Use `mongo::getReplicaSetUrl()` not `getConnectionString()` |
| Testcontainers slow in CI | Use `static @Container` — shared across all test methods in the class |
| `AuthServiceTest.register()` wrong signature | `register(RegisterRequest)` — no `HttpServletResponse` arg |
| IT test fails — old class files | Run `mvn clean test` not just `mvn test` |
