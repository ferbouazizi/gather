# Database

The remote database is in [schema.sql](../database/schema.sql) (23 tables, InnoDB). VS Code and GitHub display the diagram below;
phpMyAdmin also draws one: http://127.0.0.1/phpmyadmin > `gather` > Designer.

```mermaid
erDiagram
  users ||--|| user_preferences : has
  users ||--o{ auth_tokens : "is logged in with"
  users ||--o{ memberships : holds
  organizations ||--o{ memberships : has
  roles ||--o{ memberships : "gives a role"
  roles ||--o{ role_permissions : includes
  permissions ||--o{ role_permissions : "belongs to"
  organizations ||--o{ committees : has
  committees ||--o{ committee_members : has
  users ||--o{ committee_members : joins
  organizations ||--o{ events : plans
  events ||--o{ event_registrations : receives
  users ||--o{ event_registrations : makes
  events ||--o{ event_organizers : "is led by"
  users ||--o{ event_organizers : organizes
  event_registrations ||--o| attendance : "confirmed by"
  organizations ||--o{ tasks : has
  committees |o--o{ tasks : "works on"
  events |o--o{ tasks : "is prepared by"
  users |o--o{ tasks : "is assigned"
  organizations ||--o{ announcements : publishes
  organizations ||--o{ memory_entries : remembers
  events |o--o{ memory_entries : becomes
  memory_entries ||--o{ memory_people : mentions
  organizations ||--o{ resources : shares
  organizations |o--o{ images : stores
  users |o--o| images : "has as picture"
  users ||--o{ notifications : receives
  users ||--o{ processed_operations : sent

  users { char36 id PK
    varchar email UK
    varchar password_hash
    char36 avatar_id FK }
  organizations { char36 id PK
    enum visibility
    char8 invite_code UK
    int version }
  memberships { char36 org_id FK
    char36 user_id FK
    varchar role_id FK
    enum status }
  events { char36 id PK
    bigint starts_at
    int capacity
    tinyint open_to_all
    enum status
    int version }
  tasks { char36 id PK
    char36 assignee_id FK
    tinyint priority
    enum status
    int version }
```

`login_failures` (login protection) is not linked to another table.

## Choices to know

| Choice | Reason |
|---|---|
| The role is in `memberships`, not in `users` | The same person can lead club A and be a simple member of club B |
| Ids are UUIDs (36 characters), not 1, 2, 3 | Two phones without network can create rows and never choose the same id |
| Times are whole UTC seconds | The same number in MySQL, JSON, SQLite and Java; no time-zone error |
| `version` goes up by 1 at each edit | The server notices when two people edit the same item |
| `event_registrations` and `attendance` are separate | Registering is an intention, attending is a fact |
| `event_organizers` and `event_registrations` are separate | Organizing is not attending. An organizer manages the event without taking a place |
| `events.open_to_all` | Any student may register, for example for a job fair, without joining the organization |
| `users.avatar_id` is only an id | The picture is a file in `backend/storage/images`; the database stays small |
| `processed_operations` | An action received twice is executed once |
| `auth_tokens` stores only a SHA-256 of the token | A stolen database does not give access to sessions |

## Changing the structure

`schema.sql` creates a new database. A database that already exists receives the files of `database/migrations`
(`setup-database.ps1` runs them; running them twice is safe). Backups made before a change are in `database/backups`, which stays on this computer.

## On the phone (SQLite)

One file per account: `gather_<user id>.db`, created by `GatherDb` (a `SQLiteOpenHelper`). It contains a copy of what this
person may see, and one table that exists only on the phone:

| `sync_queue` column | Meaning |
|---|---|
| `seq` | Order in which actions are sent |
| `op_id` | Unique id of the action, to avoid duplicates |
| `type`, `payload` | What to do, and its data in JSON |
| `status` | `pending`, `conflict` or `rejected` |
| `code` | Why the server refused |

When the app is updated, `onUpgrade` adds the missing columns and never touches `sync_queue`: unsent work is kept.

To look inside: Android Studio > View > Tool Windows > App Inspection > Database Inspector.
