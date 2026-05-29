# Database Schema

```mermaid
erDiagram
  Organization ||--o{ User : has
  Organization ||--o{ Project : has
  Project ||--o{ Task : contains
  User ||--o{ Task : assigned
  User ||--o{ RefreshToken : owns

  Organization {
    uuid id PK
    string name
    timestamp created_at
  }

  User {
    uuid id PK
    uuid organization_id FK
    string email UK
    string password_hash
    enum role
  }

  Project {
    uuid id PK
    uuid organization_id FK
    string name
  }

  Task {
    uuid id PK
    uuid project_id FK
    uuid organization_id FK
    uuid assignee_id FK
    string title
    enum priority
    enum status
    timestamp due_date
    timestamp completed_at
  }
```

## Design decision: denormalized `organization_id` on `tasks`

Tasks store `organization_id` in addition to `project_id` so list and cache queries filter by organization and assignee without joining `projects` on every request. A composite index `(organization_id, assignee_id, status)` supports the primary list endpoint and RBAC scoping.
