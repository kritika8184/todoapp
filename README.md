# Team Task Tracker API

REST API for a team-based task tracker with JWT authentication, role-based access control (RBAC), Redis caching, and Docker deployment. Optional React task board, analytics, and SSE notifications.

## Quick start

```bash
docker compose up --build
```

| Service   | URL                          |
|-----------|------------------------------|
| API       | http://localhost:8080        |
| Swagger   | http://localhost:8080/swagger-ui.html |
| Frontend  | http://localhost:5173        |

### Demo credentials (seed data)

| Email            | Password      | Role    |
|------------------|---------------|---------|
| admin@acme.com   | Password123!  | ADMIN   |
| manager@acme.com | Password123!  | MANAGER |
| member@acme.com| Password123!  | MEMBER  |

## API overview

- `POST /api/v1/auth/register` — create org + admin user
- `POST /api/v1/auth/login` — access + refresh tokens
- `POST /api/v1/auth/refresh` — rotate refresh token
- `GET/POST/PATCH/DELETE /api/v1/users` — ADMIN only
- `GET/POST/PATCH/DELETE /api/v1/projects` — MANAGER/ADMIN write
- `POST /api/v1/projects/{id}/tasks` — create task
- `GET /api/v1/tasks` — list (pagination, filters: `status`, `priority`, `assignee`)
- `GET/PATCH/DELETE /api/v1/tasks/{id}`
- `PATCH /api/v1/tasks/{id}/status` — enforced transitions
- `GET /api/v1/analytics/tasks` — MANAGER/ADMIN
- `GET /api/v1/notifications/stream` — SSE for assignee

See [docs/schema.md](docs/schema.md) and [postman/collection.json](postman/collection.json).

## RBAC

Enforced in Spring Security (`SecurityFilterChain` + `TaskAuthorizationManager`), not in controllers.

| Role    | Permissions |
|---------|-------------|
| ADMIN   | Full org access including user management |
| MANAGER | Projects, tasks, assign members; status changes on any task |
| MEMBER  | View/update only assigned tasks; status change only as assignee |

## Status transitions

`TODO → IN_PROGRESS → IN_REVIEW → DONE`  
Any of `TODO`, `IN_PROGRESS`, `IN_REVIEW` may move to `BLOCKED`.  
`BLOCKED → TODO` (recovery).

## Caching strategy

**What is cached:** Task list responses when `assignee` query param is present.

**Key pattern:**  
`tasks:list:org:{orgId}:assignee:{assigneeId}:p:{page}:l:{limit}:st:{status}:pr:{priority}`

**TTL:** 5 minutes (configurable via `CACHE_TASK_LIST_TTL_MINUTES`).

**Invalidation:** On task create, update (including reassign), status change, or delete, all keys matching `tasks:list:*:assignee:{userId}:*` are removed via Redis `SCAN` (not `KEYS`).

## Database design decision

`tasks.organization_id` is denormalized from the project’s organization so list/filter queries and the composite index `(organization_id, assignee_id, status)` avoid joining `projects` on every read. This trades a small write-time consistency requirement (set `organization_id` from project on create) for faster member task lists and cache key scoping.

## Error format

```json
{
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "due_date must be a future date"
}
```

## Improvements with more time

- Rate limiting and audit log for auth events
- Redis pub/sub for SSE across multiple API instances
- Invite-based org registration
- Broader integration test coverage and CI pipeline
- Refresh token family reuse alerts to security monitoring

## Local development (without Docker)

Requires PostgreSQL and Redis running locally, then:

```bash
./mvnw spring-boot:run
```
