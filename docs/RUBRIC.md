# Rubric checklist

Requirement, where it is, and how it was checked. Automated tests: `scripts\test-all.ps1`. "Emulator" = done by hand on the emulator (Android 16).

| Requirement | Points | Implementation | Check |
|---|---|---|---|
| Environment installed | 2 | Android Studio, SDK 36, emulator `gather`, XAMPP | Project builds; server answers |
| Project tree | 3 | `android`, `backend`, `database`, `scripts`, `docs` | See TECHNICAL.md |
| Structured layouts and widgets | 10 | `res/layout`, English and French texts | Emulator; `TextsTest` |
| Fluid navigation | 5 | `HomeActivity` (5 tabs), `Nav.java` | `JourneyTest`; emulator |
| Login and registration | 5 | `LoginActivity`, `RegisterActivity`, `login.php`, `register.php` | PHP "Authentication"; `JourneyTest` |
| Core features | 15 | Organizations, members, committees, events, tasks, announcements, memory, resources, insights | PHP tests; `SyncTest`; emulator |
| Roles and privileges | 5 | `memberships`, `role_permissions`, `event_organizers`, `Access.php` | PHP tests (refusals for members, leaders, organizers, outsiders) |
| SQLite persistence | 5 | `GatherDb`, `SyncQueue`; `Session` (SharedPreferences) | `SyncTest`; network cut on the emulator |
| Timer | 10 | `Countdown.java`, `HomeActivity.java` | `JourneyTest` (the text changes); emulator |
| ProgressBar | 10 | `row_event`, `row_bar`, event screen, login, lists | `JourneyTest` (bar 0 to 100); `SyncTest`; `RulesTest`; emulator |
| PHP/MySQL backend | 10 | `backend`, `database/schema.sql` | 135 PHP checks |
| Local and remote synchronization | 10 | `SyncManager`, `sync_push.php`, `sync_pull.php` | `SyncTest`: offline, sent once, conflict, refusal; row checked in MariaDB |
| Profiles and preferences | 5 | `ProfileFragment` (picture), `ProfileEditActivity`, `PreferencesActivity` | PHP "profile updated", "preferences updated"; emulator: reminder changed, then read in MariaDB |
| Sorted and filtered data | 5 | `ListScreen`: search, filters, sort; `MyEventsFragment`: two independent filters | `RulesTest`; `JourneyTest` (task and event filters); emulator |
| Bonus: GPS | 5 | `Gps.java`: position of an event, distance | Emulator: position saved, "2.0 km from you" (simulated position) |
| Bonus: implicit intents | 5 | Maps, share, calendar, web links | Emulator: Maps and share opened; calendar opened up to Google's sign-in |
| Bonus: multimedia | 5 | `ImagePicker`: camera and gallery | Emulator: photo taken and uploaded, gallery picture chosen, for an event and for the profile; `SyncTest` (pictures) |
| Bonus: notifications | 5 | `Notifier`, `Reminders` | `SyncTest` (reminder); emulator: announcement and event reminder, and a tap opens them |
