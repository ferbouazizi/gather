# API

Base address: `http://127.0.0.1/gather/api/` on the PC, `http://10.0.2.2/gather/api/` from the emulator.

- Requests and answers are JSON. Success: `{"success":1, ...}`. Error: `{"success":0, "code":"...", "message":"..."}` with an HTTP error status.
- After login, send the header `Authorization: Bearer <token>`. Sessions last 30 days.

| Script | Method | Login needed | Sends | Receives |
|---|---|---|---|---|
| `health.php` | GET | no | - | `app` |
| `register.php` | POST | no | `full_name, email, password, university` | `token, user` |
| `login.php` | POST | no | `email, password` | `token, user` |
| `logout.php` | POST | yes | - | - |
| `password.php` | POST | yes | `current, new` | - (other sessions are closed) |
| `join.php` | POST | yes | `code` | `org_id` |
| `sync_push.php` | POST | yes | `operations` (maximum 200) | `results`, one per operation |
| `sync_pull.php` | GET | yes | - | `server_time, user_id, tables` |
| `image_upload.php?id=&org_id=` | POST | yes | the picture itself (JPEG, PNG, WebP, maximum 5 MB). Without `org_id`: my profile picture | - |
| `image.php?id=` | GET | yes | - | the picture, only for people who may see it |

Frequent statuses: 400 invalid data, 401 not logged in, 403 not allowed, 404 missing, 405 wrong method, 409 conflict with the current state,
413/415 picture too big or wrong type, 429 too many login attempts (8 failures in 15 minutes).

## Sending changes: `sync_push.php`

```json
{"operations":[{"op_id":"5f0c...","type":"task.status","payload":{"id":"b1d2...","status":"done"}}]}
```
```json
{"success":1,"results":[{"op_id":"5f0c...","status":"applied","code":"","message":""}]}
```

`status` is `applied`, `conflict` (someone edited the item first) or `rejected` (not allowed or invalid).
Sending the same `op_id` again is safe: it is not executed twice.

For `*.save`: without `base_version` (or with 0) the item is created; with `base_version` it is edited, if that is still the server's version.

| Type | Payload | Who |
|---|---|---|
| `profile.update` | `full_name, university, bio, base_version` | oneself |
| `profile.avatar` | `avatar_id` (a picture I uploaded, or null to remove it) | oneself, never another person |
| `preferences.update` | `notify_tasks, notify_events, notify_announcements` (0/1), `reminder_hours` (1-168) | oneself |
| `notification.read` | `id`, or nothing for all | oneself |
| `org.save` | `id, name, tagline, description, category, university, visibility, base_version` | anyone creates; `org.manage` edits |
| `org.new_code` | `org_id` | `org.manage` |
| `membership.request` | `org_id` | anyone, for a public organization |
| `membership.respond` | `org_id, accept` | the invited person |
| `membership.leave` | `org_id` | oneself, except the last administrator |
| `membership.decide` | `org_id, user_id, approve` | `members.manage` |
| `membership.invite` | `org_id, email` | `members.manage` |
| `membership.remove` | `org_id, user_id` | `members.manage` |
| `membership.role` | `org_id, user_id, role_id` | `roles.assign` |
| `committee.save` | `id, org_id, name, description, leader_id, base_version` | `committees.manage` |
| `committee.delete` | `id` | `committees.manage` |
| `committee.member` | `committee_id, user_id, member` | `committees.manage` or its leader |
| `event.save` | `id, org_id, title, description, location, latitude, longitude, starts_at, ends_at, capacity, open_to_all, image_id, base_version` | `events.manage`; editing: also an organizer of the event |
| `event.status` | `id, status` (planned, completed, cancelled) | `events.manage`, or an organizer of the event |
| `event.organizer` | `event_id, user_id, organizer` (0/1) | `events.manage`, or an organizer of the event |
| `event.register` | `event_id, registered` | members; any student if the event is open to all |
| `event.attendance` | `event_id, user_id, attended` | `attendance.record`, or an organizer of the event |
| `task.save` | `id, org_id, committee_id, event_id, title, description, assignee_id, priority` (1-3), `due_at, base_version` | `tasks.manage`, the committee's leader, or an organizer of the event |
| `task.status` | `id, status` (todo, doing, done) | the assignee, or who manages the task |
| `task.delete` | `id` | `tasks.manage`, the committee's leader, or an organizer of the event |
| `announcement.save` / `.delete` | `id, org_id, title, body, important, base_version` / `id` | `announcements.publish` |
| `memory.save` / `.delete` | `id, org_id, title, description, category, occurred_at, event_id, image_id, people, base_version` / `id` | `memory.write`; deleting another author's entry needs `org.manage` |
| `resource.save` / `.delete` | `id, org_id, title, url, description, category, base_version` / `id` | `resources.write` |

## Permissions by role

| Permission | Administrator | Committee leader | Member |
|---|---|---|---|
| `org.manage`, `members.manage`, `roles.assign`, `committees.manage`, `events.manage`, `tasks.manage`, `announcements.publish` | yes | no | no |
| `attendance.record`, `tasks.committee`, `memory.write`, `resources.write`, `insights.view` | yes | yes | no |

An organizer of an event can manage that event and its tasks, whatever their role; nothing else changes for them.
Members can read, register for events, and change the status of their own tasks.
