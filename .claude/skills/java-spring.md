# Skill: Java Spring Boot

Standards and patterns for the AI Personal Expense Tracker — auth-service and expense-service.

---

## Package Structure

```
com.expensetracker.auth/
├── config/          # SecurityConfig, CorsConfig
├── controller/      # AuthController
├── document/        # UserDocument (MongoDB)
├── dto/
│   ├── request/     # RegisterRequest, LoginRequest
│   └── response/    # AuthResponse, RegisterResponse, ApiError
├── exception/       # EmailAlreadyExistsException, InvalidCredentialsException, InvalidTokenException
├── repository/      # UserRepository
├── security/        # UserPrincipal, RateLimitFilter
├── service/         # AuthService, JwtService, TokenService
├── util/            # CookieUtil, CorrelationIdFilter
└── validation/      # ValidPassword, PasswordPolicyValidator

com.expensetracker.expense/
├── config/          # SecurityConfig, CorsConfig
├── controller/      # ExpenseController
├── dto/
│   ├── request/     # ExpenseRequest
│   └── response/    # ExpenseResponse, PagedResponse, ApiError
├── entity/          # Expense, User (shadow table)
├── enums/           # Category, PaymentMethod
├── exception/       # ResourceNotFoundException, GlobalExceptionHandler
├── repository/      # ExpenseRepository, UserRepository
├── security/        # JwksKeyProvider, JwtAuthenticationFilter, UserPrincipal, SecurityUtils
└── service/         # ExpenseService, UserProvisioningService
```

---

## MUST-FOLLOW Patterns

### userId always from SecurityContext
```java
// ✅ Correct
UUID userId = SecurityUtils.getCurrentUserId();

// ❌ Never
UUID userId = request.getUserId();   // Never trust client-provided userId
```

### Service layer transactions
```java
@Service
@Transactional(readOnly = true)      // class-level default: read-only
public class ExpenseService {

    @Transactional                    // override for writes
    public ExpenseResponse create(ExpenseRequest req, UUID userId) { ... }

    public ExpenseResponse findById(UUID expenseId, UUID userId) { ... }  // inherits readOnly
}
```

### Ownership enforcement returns 404 (not 403)
```java
// ✅ Prevents resource enumeration — attacker can't tell if ID exists
private Expense findOwnedExpense(UUID expenseId, UUID userId) {
    return expenseRepository.findByExpenseIdAndUserUserId(expenseId, userId)
        .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
}

// ❌ Never return 403 for ownership mismatch — reveals the resource exists
```

### Never return entities from service methods
```java
// ✅ Always map to DTO before returning
public ExpenseResponse findById(UUID expenseId, UUID userId) {
    Expense expense = findOwnedExpense(expenseId, userId);
    return toResponse(expense);      // Entity never leaves the service layer
}
```

### Explicit @RequestParam names (required — -parameters flag not guaranteed)
```java
// ✅ Always name explicitly
@RequestParam(name = "category", required = false) Category category

// ❌ Spring can't resolve name without -parameters compiler flag
@RequestParam(required = false) Category category
```

---

## Entity Patterns

```java
@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "expense_id", updatable = false, nullable = false)
    private UUID expenseId;

    @ManyToOne(fetch = FetchType.LAZY)          // Always LAZY
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private Category category;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;                  // BigDecimal for money, never double/float

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() { updatedAt = Instant.now(); }
}
```

---

## Repository Patterns

```java
public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    // Ownership-safe lookup — returns empty if expense belongs to a different user
    Optional<Expense> findByExpenseIdAndUserUserId(UUID expenseId, UUID userId);

    // Always use @Param on JPQL parameters
    @Query("""
        SELECT e FROM Expense e
        WHERE e.user.userId = :userId
          AND (:category IS NULL OR e.category = :category)
          AND (:paymentMethod IS NULL OR e.paymentMethod = :paymentMethod)
          AND (:fromDate IS NULL OR e.expenseDate >= :fromDate)
          AND (:toDate IS NULL OR e.expenseDate <= :toDate)
        ORDER BY e.expenseDate DESC, e.createdAt DESC
        """)
    Page<Expense> findAllFiltered(
        @Param("userId") UUID userId,
        @Param("category") Category category,
        @Param("paymentMethod") PaymentMethod paymentMethod,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        Pageable pageable
    );
}
```

---

## Exception Handling

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String message = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.joining("; "));
        return new ApiError(Instant.now(), 400, "VALIDATION_ERROR", message, req.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiError handleUnexpected(Exception ex, HttpServletRequest req) {
        log.error("Unhandled exception at {}: {}", req.getRequestURI(), ex.getMessage(), ex);
        // NEVER expose stack trace or ex.getMessage() in the response body
        return new ApiError(Instant.now(), 500, "INTERNAL_ERROR", "An unexpected error occurred", req.getRequestURI());
    }
}
```

---

## Security Config Pattern

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    return http
        .csrf(AbstractHttpConfigurer::disable)        // Stateless JWT — no CSRF needed
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/v1/auth/register",
                             "/api/v1/auth/login",
                             "/api/v1/auth/refresh",
                             "/api/v1/auth/.well-known/jwks.json",
                             "/actuator/health").permitAll()
            .anyRequest().authenticated()
        )
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
        .build();
}
```

---

## Common Pitfalls in This Project

| Pitfall | Fix |
|---------|-----|
| JWKS endpoint blocked by Security | Add full path `/api/v1/auth/.well-known/jwks.json` to permitAll — not just `/.well-known/jwks.json` |
| MongoDB auth failure | URI must include credentials: `mongodb://root:rootpassword@localhost:27017/auth_db?authSource=admin` |
| `CHAR(3)` vs `VARCHAR(3)` Hibernate mismatch | Use `columnDefinition = "CHAR(3)"` or migrate column to `VARCHAR(3)` |
| `@RequestParam` name resolution failure | Always set `name = "..."` explicitly — never rely on reflection |
| `JWT_PRIVATE_KEY_PEM` not set | JwtService auto-generates ephemeral key in dev when env var is blank |
| Stack trace in error response | Log with `log.error(...)`, return only a generic message string |
| N+1 queries on expense list | `findAllFiltered` uses JPQL — no join fetch needed since user is not returned |
