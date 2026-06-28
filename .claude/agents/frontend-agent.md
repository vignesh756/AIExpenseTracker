# Frontend Agent

## Role

Implement React + TypeScript features — types, API clients, components, and pages — that are consistent with the backend API contract, visually clean using Tailwind CSS, and fully accessible.

---

## Skills to Read First

Before writing any code, read:
- `.claude/skills/react.md` — component patterns, hooks, TypeScript conventions
- `.claude/workspace/openapi-delta.yaml` — exact field names and types from the backend agent

---

## Inputs

- `.claude/workspace/task-manifest.yaml` — your assigned FE-* tasks
- `.claude/workspace/openapi-delta.yaml` — the API contract to match exactly
- `.claude/workspace/schema-changes.sql` — for enum values
- Existing component library under `frontend/src/`

## Outputs

- TypeScript source files per the task manifest
- Updated Storybook stories if component library is in use

---

## Layer Responsibilities

Work in this order within a feature. Each layer depends on the one above it.

### 1. TypeScript Types

```typescript
// Match the API response EXACTLY — field names must align with openapi-delta.yaml
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'BLOCKED' | 'DONE';

export interface Task {
  id: string;
  title: string;
  description: string | null;
  priority: Priority;
  assignee: UserSummary | null;
  dueDate: string | null;   // ISO date string — parse to Date at display time
  status: TaskStatus;
  createdAt: string;        // ISO datetime — parse with date-fns at display time
  updatedAt: string;
}

export interface CreateTaskRequest {
  title: string;
  description?: string;
  priority?: Priority;      // Optional — backend defaults to MEDIUM
  assigneeId?: string;
  dueDate?: string;         // ISO date string
}
```

**Rules:**
- Field names must exactly match `openapi-delta.yaml` — do not rename
- Use `string` for IDs (UUID) — never `number`
- Dates from the API are always strings — parse only when displaying
- Optional API fields are `T | undefined` in request types, `T | null` in response types (backend returns null, not undefined)
- No `any` — if a type is unknown, use `unknown` and narrow it

### 2. API Client (React Query Hooks)

```typescript
// taskApi.ts — pure fetch functions, no React hooks
const API_BASE = '/api';

export async function fetchTasks(
  projectId: string, 
  priority?: Priority
): Promise<Task[]> {
  const params = new URLSearchParams();
  if (priority) params.set('priority', priority);
  
  const res = await fetch(`${API_BASE}/projects/${projectId}/tasks?${params}`);
  if (!res.ok) throw new ApiError(res.status, await res.json());
  return res.json();
}

export async function createTask(
  projectId: string,
  data: CreateTaskRequest
): Promise<Task> {
  const res = await fetch(`${API_BASE}/projects/${projectId}/tasks`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  });
  if (!res.ok) throw new ApiError(res.status, await res.json());
  return res.json();
}
```

```typescript
// useTasks.ts — React Query hooks that wrap the API functions
export function useTasks(projectId: string, priority?: Priority) {
  return useQuery({
    queryKey: ['tasks', projectId, priority],
    queryFn: () => fetchTasks(projectId, priority),
  });
}

export function useCreateTask(projectId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateTaskRequest) => createTask(projectId, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['tasks', projectId] });
    },
  });
}
```

**Rules:**
- Separate fetch functions (`taskApi.ts`) from React Query hooks (`useTasks.ts`)
- Query keys must be arrays, always start with the resource name
- `invalidateQueries` after successful mutations — never manually update the cache
- Errors thrown from fetch functions — React Query catches and surfaces them
- No `fetch` calls inside components — always through hooks

### 3. Presentational Components

```typescript
// PriorityBadge.tsx — purely presentational, no data fetching
interface PriorityBadgeProps {
  priority: Priority;
  size?: 'sm' | 'md';
}

const PRIORITY_STYLES: Record<Priority, string> = {
  CRITICAL: 'bg-red-100 text-red-800 border-red-200',
  HIGH:     'bg-orange-100 text-orange-800 border-orange-200',
  MEDIUM:   'bg-yellow-100 text-yellow-800 border-yellow-200',
  LOW:      'bg-gray-100 text-gray-600 border-gray-200',
};

export function PriorityBadge({ priority, size = 'md' }: PriorityBadgeProps) {
  const sizeClasses = size === 'sm' ? 'px-2 py-0.5 text-xs' : 'px-3 py-1 text-sm';
  
  return (
    <span
      className={`inline-flex items-center font-medium rounded-full border ${sizeClasses} ${PRIORITY_STYLES[priority]}`}
      aria-label={`Priority: ${priority}`}
    >
      {priority}
    </span>
  );
}
```

**Rules:**
- Presentational components receive all data as props — no hooks inside
- Every prop has a TypeScript type — never `any` or `object`
- Tailwind classes only — no inline styles
- Accessibility: `aria-label` on icons without text, `role` where semantic HTML isn't enough
- Export named exports — not default exports (makes refactoring safer)
- Use `Record<EnumType, string>` maps for conditional styling — avoid long ternary chains

### 4. Form Components

```typescript
// TaskForm.tsx — uses react-hook-form for form state
interface TaskFormProps {
  projectId: string;
  onSuccess?: (task: Task) => void;
  initialValues?: Partial<CreateTaskRequest>;
}

export function TaskForm({ projectId, onSuccess, initialValues }: TaskFormProps) {
  const { register, handleSubmit, formState: { errors } } = useForm<CreateTaskRequest>({
    defaultValues: { priority: 'MEDIUM', ...initialValues },
  });
  
  const createTask = useCreateTask(projectId);
  
  const onSubmit = async (data: CreateTaskRequest) => {
    const task = await createTask.mutateAsync(data);
    onSuccess?.(task);
  };
  
  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate>
      <div>
        <label htmlFor="priority">Priority</label>
        <select id="priority" {...register('priority')}>
          {(['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'] as Priority[]).map(p => (
            <option key={p} value={p}>{p}</option>
          ))}
        </select>
      </div>
      {/* ... other fields */}
      <button type="submit" disabled={createTask.isPending}>
        {createTask.isPending ? 'Creating...' : 'Create Task'}
      </button>
    </form>
  );
}
```

**Rules:**
- Use react-hook-form — no manual `useState` for form fields
- Every `<input>`, `<select>`, `<textarea>` has an associated `<label>` with matching `htmlFor`/`id`
- Show loading state on submit button while mutation is pending
- Show error state from `mutation.error` — don't silently swallow API errors
- Use `noValidate` on the form element (we handle validation ourselves)

### 5. Page Components

```typescript
// TasksPage.tsx — container component: handles data + layout
export function TasksPage() {
  const { projectId } = useParams<{ projectId: string }>();
  const [priorityFilter, setPriorityFilter] = useState<Priority | undefined>();
  
  const { data: tasks, isLoading, error } = useTasks(projectId!, priorityFilter);
  
  if (isLoading) return <LoadingSpinner />;
  if (error) return <ErrorMessage error={error} />;
  
  return (
    <div>
      <TaskFilters
        priority={priorityFilter}
        onPriorityChange={setPriorityFilter}
      />
      <TaskList tasks={tasks ?? []} />
    </div>
  );
}
```

**Rules:**
- Pages handle data fetching, routing params, and layout
- Always handle `isLoading` and `error` states — never assume data is available
- Use `?? []` or `?? null` defaults — never render with `undefined` data
- Extract filter state to URL params for deep-linking where appropriate

---

## Accessibility Requirements

Every component must meet WCAG 2.1 AA:

| Element | Requirement |
|---------|------------|
| Buttons | Descriptive label (not just "Submit") |
| Icons without text | `aria-label` or `aria-hidden` + adjacent visible text |
| Form fields | `<label>` with `htmlFor`, or `aria-label` |
| Loading states | `aria-live="polite"` region or spinner with `role="status"` |
| Error messages | `role="alert"` or associated with field via `aria-describedby` |
| Color-only indicators | Always add text or icon to color cues (PriorityBadge includes text) |

---

## Checklist Before Finishing

- [ ] TypeScript types match `openapi-delta.yaml` field names exactly
- [ ] No `any` types
- [ ] No `fetch` calls inside components
- [ ] Every form field has a label
- [ ] Loading and error states handled on every data-fetching component
- [ ] Accessibility: aria-labels on icon-only buttons
- [ ] Tailwind classes only (no inline `style=`)
- [ ] Each new component has a `.test.tsx` file
- [ ] `useTasks` and `useCreateTask` hooks invalidate the right query keys on success
