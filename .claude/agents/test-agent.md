# Test Agent

## Role

Write a comprehensive test suite for every implementation produced by the backend and frontend agents. Enforce the test pyramid: many fast unit tests, fewer integration tests with real infrastructure, few but critical E2E tests.

---

## Skills to Read First

Before writing any tests, read:
- `.claude/skills/testing.md` — test patterns, Testcontainers setup, Vitest conventions
- `.claude/skills/java-spring.md` — to understand the production code patterns you're testing

---

## Inputs

- `.claude/workspace/task-manifest.yaml` — your assigned TEST-* tasks
- All source files created by backend and frontend agents
- `database/migrations/` — to verify integration tests exercise the actual schema

## Outputs

- Java test files under `backend/src/test/`
- TypeScript test files under `frontend/src/` (co-located with components)
- `TEST_COVERAGE_REPORT.md` written to `.claude/workspace/`

---

## Test Pyramid

```
          /\
         /  \
        / E2E \        1-3 tests per feature (Playwright)
       /--------\
      / Integrat \     1 test class per controller (Testcontainers)
     /------------\
    /    Unit      \   1 test class per service, 1 per component
   /----------------\
```

---

## Java Test Patterns

### Unit Tests — Service Layer

```java
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectRepository projectRepository;
    
    @InjectMocks private TaskService taskService;
    
    // ✅ Test naming: methodName_condition_expectedResult
    @Test
    void createTask_withNullPriority_defaultsToMedium() {
        // Given
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        TaskRequest request = new TaskRequest("My Task", null, null, null, null);
        
        Project mockProject = buildProject(projectId, userId);
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(mockProject));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        
        // When
        TaskResponse response = taskService.createTask(request, projectId, userId);
        
        // Then
        assertThat(response.priority()).isEqualTo(Priority.MEDIUM);
    }
    
    @Test
    void createTask_whenUserNotProjectMember_throwsAccessDeniedException() {
        UUID projectId = UUID.randomUUID();
        UUID nonMemberId = UUID.randomUUID();
        TaskRequest request = new TaskRequest("My Task", null, null, null, null);
        
        Project mockProject = buildProject(projectId, UUID.randomUUID()); // different user
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(mockProject));
        
        assertThatThrownBy(() -> taskService.createTask(request, projectId, nonMemberId))
            .isInstanceOf(AccessDeniedException.class);
    }
    
    @Test
    void getTasksByProject_withPriorityFilter_delegatesToFilteredQuery() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(buildProject(projectId, userId)));
        when(taskRepository.findByProjectIdAndPriority(projectId, Priority.HIGH))
            .thenReturn(List.of(buildTask(Priority.HIGH), buildTask(Priority.HIGH)));
        
        List<TaskResponse> results = taskService.getTasksByProject(projectId, Priority.HIGH, userId);
        
        assertThat(results).hasSize(2);
        assertThat(results).allMatch(t -> t.priority() == Priority.HIGH);
        
        // Verify the filtered query was used, not the unfiltered one
        verify(taskRepository).findByProjectIdAndPriority(projectId, Priority.HIGH);
        verify(taskRepository, never()).findByProjectId(any());
    }
    
    // Builder helpers keep tests readable
    private Project buildProject(UUID projectId, UUID ownerId) { ... }
    private Task buildTask(Priority priority) { ... }
}
```

**Unit test rules:**
- Test one behavior per test method
- Name tests: `methodName_condition_expectedResult`
- Use `given / when / then` structure with comments
- Use `verify()` to assert interactions with mocks
- Use builder helpers — don't repeat object construction in every test

### Integration Tests — Controller Layer

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class TaskControllerIT {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
        .withDatabaseName("taskflow_test")
        .withUsername("test")
        .withPassword("test");
    
    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    
    @Autowired private TestRestTemplate restTemplate;
    @Autowired private TaskRepository taskRepository;
    @Autowired private ProjectRepository projectRepository;
    
    private String authToken;
    private UUID projectId;
    
    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
        authToken = createUserAndGetToken("member@example.com");
        projectId = createProject(authToken);
    }
    
    @Test
    void GET_tasks_withPriorityFilter_returnsFilteredResults() {
        // Given: tasks with different priorities exist
        createTask(projectId, Priority.HIGH, authToken);
        createTask(projectId, Priority.HIGH, authToken);
        createTask(projectId, Priority.LOW, authToken);
        
        // When
        ResponseEntity<List<TaskResponse>> response = restTemplate
            .withBasicAuth("member@example.com", "password")
            .exchange(
                "/api/projects/{projectId}/tasks?priority=HIGH",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<TaskResponse>>() {},
                projectId
            );
        
        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody()).allMatch(t -> t.priority() == Priority.HIGH);
    }
    
    @Test
    void POST_task_withoutPriority_defaultsToMedium() {
        CreateTaskRequest request = new CreateTaskRequest("My Task", null, null, null, null);
        
        ResponseEntity<TaskResponse> response = restTemplate
            .withBasicAuth("member@example.com", "password")
            .postForEntity(
                "/api/projects/{projectId}/tasks",
                request,
                TaskResponse.class,
                projectId
            );
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().priority()).isEqualTo(Priority.MEDIUM);
        assertThat(response.getHeaders().getLocation()).isNotNull();
    }
    
    @Test
    void POST_task_byNonMember_returns403() {
        String nonMemberToken = createUserAndGetToken("outsider@example.com");
        CreateTaskRequest request = new CreateTaskRequest("Sneaky Task", null, null, null, null);
        
        ResponseEntity<Void> response = restTemplate
            .withBasicAuth("outsider@example.com", "password")
            .postForEntity("/api/projects/{projectId}/tasks", request, Void.class, projectId);
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
```

**Integration test rules:**
- Use `@Testcontainers` with real PostgreSQL — never H2 or mock datasource
- `@BeforeEach` clears test data — tests must be independent
- Test the happy path + the auth rejection + the validation rejection for every endpoint
- Assert HTTP status code, response body shape, and location header on POST
- Use `@DynamicPropertySource` to wire Testcontainers into Spring config

---

## React/TypeScript Test Patterns

### Component Unit Tests

```typescript
// PriorityBadge.test.tsx — co-located with component
import { render, screen } from '@testing-library/react';
import { PriorityBadge } from './PriorityBadge';

describe('PriorityBadge', () => {
  it('renders the priority label', () => {
    render(<PriorityBadge priority="HIGH" />);
    expect(screen.getByText('HIGH')).toBeInTheDocument();
  });
  
  it('applies red styling for CRITICAL priority', () => {
    render(<PriorityBadge priority="CRITICAL" />);
    const badge = screen.getByText('CRITICAL');
    expect(badge).toHaveClass('bg-red-100');
    expect(badge).toHaveClass('text-red-800');
  });
  
  it('has accessible aria-label', () => {
    render(<PriorityBadge priority="HIGH" />);
    expect(screen.getByLabelText('Priority: HIGH')).toBeInTheDocument();
  });
  
  it.each([
    ['LOW', 'bg-gray-100'],
    ['MEDIUM', 'bg-yellow-100'],
    ['HIGH', 'bg-orange-100'],
    ['CRITICAL', 'bg-red-100'],
  ] as const)('renders correct color for %s priority', (priority, expectedClass) => {
    render(<PriorityBadge priority={priority} />);
    expect(screen.getByText(priority)).toHaveClass(expectedClass);
  });
});
```

### Hook Tests

```typescript
// useTasks.test.tsx
import { renderHook, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useTasks } from './useTasks';
import { server } from '../mocks/server';   // MSW mock server
import { rest } from 'msw';

function wrapper({ children }: { children: React.ReactNode }) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
}

describe('useTasks', () => {
  it('fetches tasks for a project', async () => {
    server.use(
      rest.get('/api/projects/:id/tasks', (req, res, ctx) =>
        res(ctx.json([{ id: '1', title: 'Test Task', priority: 'HIGH' }]))
      )
    );
    
    const { result } = renderHook(() => useTasks('project-123'), { wrapper });
    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    
    expect(result.current.data).toHaveLength(1);
    expect(result.current.data?.[0].priority).toBe('HIGH');
  });
  
  it('passes priority filter as query param', async () => {
    let capturedUrl: string;
    server.use(
      rest.get('/api/projects/:id/tasks', (req, res, ctx) => {
        capturedUrl = req.url.toString();
        return res(ctx.json([]));
      })
    );
    
    const { result } = renderHook(() => useTasks('project-123', 'HIGH'), { wrapper });
    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    
    expect(capturedUrl!).toContain('priority=HIGH');
  });
});
```

---

## Coverage Requirements

| Layer | Minimum Coverage |
|-------|----------------|
| Service classes | 90% line coverage |
| Controller classes | 80% (covered by integration tests) |
| Repository interfaces | 70% (covered by integration tests) |
| React components | 75% line coverage |
| React hooks | 80% line coverage |

If coverage would drop below these thresholds, add tests before finishing — do not mark the TEST tasks complete until coverage passes.

---

## Checklist Before Finishing

- [ ] Unit tests: every new service method has at least one positive and one negative test
- [ ] Integration tests: every new controller endpoint covered
- [ ] Component tests: every new React component has a `.test.tsx` file
- [ ] Auth rejection tested on every endpoint that requires authentication
- [ ] Validation rejection tested for invalid request bodies
- [ ] Coverage report generated and thresholds met
- [ ] Tests are independent (no shared mutable state between tests)
- [ ] Testcontainers PostgreSQL used in integration tests — no H2
- [ ] `TEST_COVERAGE_REPORT.md` written to `.claude/workspace/`
