# How GATHER works

## The big picture

```mermaid
flowchart LR
  U[User taps] --> A[Actions.java]
  A -->|one transaction| L[(SQLite tables)]
  A -->|same transaction| Q[(sync_queue)]
  L --> S[Screen updates at once]
  Q --> M[SyncManager, background thread]
  M -->|1. push: JSON over HTTP| P[PHP API]
  P -->|PDO| D[(MariaDB)]
  P -->|2. pull: everything I may see| M
  M --> L
```

Screens only read SQLite. They never wait for the network, so the app works the same offline.

## Example: finishing a task

1. The person ticks the task. `Actions.java` changes the row in SQLite **and** adds `task.status` to `sync_queue`, in one transaction: both happen, or neither.
2. The screen reads SQLite again and shows the task as done.
3. `SyncManager` sends the queue to `sync_push.php`. PHP checks the session, the permission and the data, then updates MariaDB.
4. PHP answers `applied`: the action leaves the queue.
5. `sync_pull.php` sends back everything this person may see, and the app replaces its SQLite copy with it.

Without network, steps 1 and 2 are the same; 3 to 5 happen when the connection returns.

## Synchronization rules

| Situation | What happens |
|---|---|
| No network | The action stays in the queue |
| The answer is lost and the phone sends again | The server recognizes the `op_id` and does not repeat the action |
| Two people edit the same item | The first edit is saved. The second person chooses "Keep my version" or "Discard my change" |
| Two people change the status of a task or event | The last one wins |
| The server refuses (permission, event full...) | The action is shown with the reason; the person decides |
| Two people want the last place | PHP locks the event row: one succeeds, the other is refused |

Synchronization starts after each change, when the network returns, every 60 seconds while the home screen is visible (`Timer`),
with the "Synchronize" button, and when the app is closed (`JobScheduler`).

## Where to find things

| Folder | Content |
|---|---|
| `android/.../ui` | Activities: one class per screen |
| `android/.../ui/lists` | Screens made of a `ListView`; `ListScreen` holds the common search, filter, sort and adapter code |
| `android/.../data` | SQLite (`GatherDb`, `Table...`), user actions (`Actions`), queue (`SyncQueue`), login state (`Session`) |
| `android/.../sync` | HTTP (`ApiClient`) and synchronization (`SyncManager`) |
| `android/.../notify` | Notifications and event reminders |
| `android/.../util` | Background work, dates, GPS, pictures, small rules |
| `android/app/src/main/res` | XML layouts, English and French texts, colors, icons |
| `backend/public/api` | The only PHP files reachable from the web |
| `backend/src` | Permissions, actions, database access |

## Design

One design system, used by every screen:

| File | Role |
|---|---|
| `values/colors.xml` | White pages, one blue, cool greys. Red means late, urgent or refused |
| `values/themes.xml` | Text styles (page title, section, card title, body, secondary, tag), buttons, fields, cards |
| `drawable/card`, `row_card`, `card_blue` | White panel with a thin border; blue card for the next event |
| `ui/Rows.java` | Fills the rows: a person, an event or a task looks the same everywhere |

People have a round picture with one straight corner (their initials until they choose a photo). Organizations have a square sign.
The visual direction is inspired by the "Company Organisation App" of the studio Digital Colliers; layouts, icons and code are our own.

## Profile pictures

1. The person chooses a photo or takes one (`ImagePicker`). Neither needs a permission.
2. `Images.importFrom` keeps the middle of the photo, 512 x 512, as a JPEG file in the app's private folder.
3. Two actions enter the queue: send the file, then `profile.avatar` with its id. It works offline.
4. PHP checks that the picture was sent by the same person, and deletes the old file.

## Security

- Passwords: `password_hash` and `password_verify`. The phone never stores the password.
- SQL: PDO prepared statements. User text is never glued into SQL.
- Permissions: the app hides buttons a person cannot use, but PHP checks again for every action. Hiding a button is not security.
- MariaDB password: only in `backend/config.local.php`, outside the web folder, outside source control and not in the app.
- The app's MariaDB account can read and write rows in `gather`, but cannot delete its tables.
- Pictures: type checked from the content, stored outside the web folder, readable only by people who may see them. A person can only change their own profile picture.
- Limit: the demo uses HTTP on this computer. On the Internet it would need HTTPS; the app already refuses plain HTTP to any other address.

## From the course, and beyond it

| From the course | Where |
|---|---|
| Activities, XML layouts, Intents | `ui`, `res/layout` |
| `SQLiteOpenHelper`, cursors, `ContentValues` | `data/GatherDb`, `data/Table...` |
| `ListView` and custom adapter | `ui/lists/ListScreen` |
| PHP/MySQL, `HttpURLConnection`, JSON | `backend`, `sync/ApiClient` |

| Beyond the course | Why |
|---|---|
| `ExecutorService` instead of `AsyncTask` | Android has deprecated `AsyncTask`. `util/Async` keeps the same idea: work in the background, result on the screen |
| PDO prepared statements instead of SQL made by joining strings (Activity 7) | Joined strings allow SQL injection |
| Fragments | The five tabs share one screen |
| Material Components (Google) | Text fields, chips, bottom navigation |
| Session token | The password is sent only to log in or to change it |
| `JobScheduler`, `AlarmManager` | Synchronize when the app is closed; remind before an event |

`Timer`, `CountDownTimer` and `ProgressBar` are required by the rubric; the course PDFs contain no worked example of them.
XAMPP installs MariaDB, which is compatible with the MySQL used here.
