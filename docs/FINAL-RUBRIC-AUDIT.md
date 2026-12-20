# Final rubric audit

Date: 2026-12-19. Criteria: `references/Bareme2026.pdf`.

Two kinds of evidence are used, and named each time:

- **By hand**: used today on the emulator (Android 16) with the signed release APK, with the screen recorded. A copy of the demo data was used, so the real demo data did not change.
- **Test**: an automated test that passed today.

**VERIFIED** means that the behavior was seen or tested. The existence of a class is never enough.

## Result

| # | Criterion | Points | Status |
|---|---|---|---|
| 1 | Development environment installed | 2 | VERIFIED |
| 2 | Project tree created and navigable | 3 | VERIFIED |
| 3 | Structured interfaces, suitable layouts and widgets | 10 | VERIFIED |
| 4 | Fluid and logical navigation | 5 | VERIFIED |
| 5 | Login and registration | 5 | VERIFIED |
| 6 | Core features of the theme | 15 | VERIFIED |
| 7 | Users with roles or privileges | 5 | VERIFIED |
| 8 | Persistence with SQLite or files | 5 | VERIFIED |
| 9 | **Timer** | 10 | VERIFIED |
| 10 | **ProgressBar** | 10 | VERIFIED |
| 11 | PHP/MySQL backend | 10 | VERIFIED |
| 12 | Local and remote synchronization | 10 | VERIFIED |
| 13 | User data: profiles, preferences | 5 | VERIFIED |
| 14 | Organized data: sorted, filtered | 5 | VERIFIED |
| | **Essential part** | **100** | |
| 15 | Bonus: GPS | 5 | VERIFIED, with a simulated position |
| 16 | Bonus: implicit intents | 5 | VERIFIED for maps and share; see the limits for web links and calendar |
| 17 | Bonus: multimedia | 5 | VERIFIED, with the emulator's virtual camera |
| 18 | Bonus: notifications | 5 | VERIFIED |
| | **Bonus** | **20** | |

No criterion is missing. This is our own check, not a grade: the professor decides.

Correction: the submission brief gave 5 points for the environment *plus* 3 for the structure. In the PDF, criterion 1.1 is worth 5 points in total: 2 + 3.

Paths are shortened: `ui/`, `data/`, `sync/`, `notify/`, `util/` are in `android/app/src/main/java/com/gather/app/`; `layout/` is in `android/app/src/main/res/`.

## The two special widgets (20 points)

### 9. Timer, 10 points: VERIFIED

**Does the countdown satisfy the criterion?** Yes. The rubric asks for a "correct and functional use of the Timer". GATHER uses two timers, each for a real need:

| Timer | Where | What it does |
|---|---|---|
| `android.os.CountDownTimer` | `ui/Countdown.java`, used by the event page, the dashboard and the organization page | Rewrites the remaining time each second. At zero, `onFinish` refreshes the screen |
| `java.util.Timer` | `ui/HomeActivity.java`, `onStart` and `onStop` | Synchronizes every 60 seconds while the app is visible |

- **How it works**: the remaining time is calculated from the date of the event in SQLite. Both timers are cancelled in `onStop`, so nothing runs behind a closed screen.
- **By hand**: the seconds go down on the dashboard and on the event page. **Test**: `JourneyTest` reads the text, waits 2.5 seconds and requires a different text.
- **Demonstrate**: Events > IEEEXtreme 21. Wait five seconds without touching anything.
- **If the professor asks for the class `Timer` itself**: open `HomeActivity.java` at "While the app is visible".
- **Evidence**: screenshot 09, video segments 6 and 14.

### 10. ProgressBar, 10 points: VERIFIED

The rubric accepts "progress or loading". GATHER shows both with `android.widget.ProgressBar`:

| ProgressBar | Where | Meaning |
|---|---|---|
| Preparation of an event | `layout/row_bar.xml`, `layout/row_event.xml`; `ui/Rows.java`; `data/Event.java` (`readiness`) | Finished tasks / all tasks |
| Insights | `ui/InsightsActivity.java` | Attendance and finished work |
| Loading | `activity_login.xml`, `activity_register.xml`, `fragment_list.xml`; `ui/AuthActivity.java` (`busy`) | Waiting for the server or for SQLite |

- **How it works**: SQL counts the tasks, `Rules.percent(done, total)` gives 0 to 100 and never divides by zero, then `setProgress`.
- **By hand**: the bar of IEEEXtreme 21 moved from 2 of 7 tasks (29 %) to 3 of 7 (43 %) and back. The loading bar is visible during login. **Test**: `JourneyTest` reads the real progress of the widget, 0 then 100; `RulesTest` covers the calculation.
- **Demonstrate**: Events > IEEEXtreme 21 > Preparation, tick "Confirm the team registrations". Untick it: the task returns to "To do", not to "Doing", so set "Doing" again in its details.
- **Evidence**: screenshot 09, video segments 6, 11 and 15.

## Essential criteria

### 1. Environment, 2 points: VERIFIED
- **Implementation**: Android Studio, Android SDK 36, emulator `gather`, XAMPP (Apache, PHP 8.2, MariaDB).
- **Evidence**: debug and release APK built today; the server answers; the app runs.
- **Demonstrate**: double-click `START-GATHER`, then `OPEN-ANDROID-STUDIO`, then Run.

### 2. Project tree, 3 points: VERIFIED
- **Implementation**: `android`, `backend`, `database`, `scripts`, `docs`. Java packages by role: `data`, `sync`, `notify`, `ui`, `util`.
- **Evidence**: the copy in `submission/source` was built and tested from another folder.
- **Demonstrate**: in Android Studio, open `ui/EventActivity.java`, then Ctrl + click on `R.layout.activity_event`.

### 3. Interfaces, 10 points: VERIFIED
- **Implementation**: XML layouts in `layout/`, shared styles in `values/`, `ListView` with custom adapters (`ui/lists/ListScreen.java`, `ui/Rows.java`). Texts in English and French.
- **By hand**: main screens opened; language changed to French and back. **Test**: `TextsTest` compares the texts of the two languages.
- **Demonstrate**: dashboard, then an organization. **Evidence**: screenshots 03 to 12.

### 4. Navigation, 5 points: VERIFIED
- **Implementation**: `ui/HomeActivity` (five tabs with fragments, menu), `ui/Nav.java` (explicit intents with extras), `ui/SectionActivity`.
- **By hand**: five tabs, menu, organization > members > back. **Test**: `JourneyTest`.
- **Demonstrate**: the five tabs, the menu, then the Back button.

### 5. Login and registration, 5 points: VERIFIED
- **Implementation**: `ui/LoginActivity`, `RegisterActivity`, `AuthActivity`, `data/Session`; `login.php`, `register.php`, `logout.php`, `password.php`; tables `users`, `auth_tokens`, `login_failures`.
- **How it works**: the app checks the fields, then PHP checks them again. Passwords are hashed with `password_hash`. The phone keeps a random token, never the password.
- **By hand**: invalid e-mail refused, new account created, wrong password refused, correct login, session kept after a restart. **Test**: `JourneyTest`, `SyncTest`, PHP "Authentication".
- **Demonstrate**: wrong password first, then the right one. **Evidence**: screenshots 01 and 02.

### 6. Core features, 15 points: VERIFIED
- **Implementation**: organizations, members, committees, events, registrations, attendance, tasks, announcements, resources, Organization Memory, insights. Screens in `ui/`, queries in `data/Table*.java`, server rules in `backend/src/ops/`.
- **By hand**: these screens were opened and a task was finished; an announcement was received. **Test**: `JourneyTest` (from registration to a finished task), `SyncTest` (attendance, insights), PHP tests.
- **Demonstrate**: IEEE ISG > Events, Tasks, Committees, Organization Memory. **Evidence**: screenshots 04 to 12.

### 7. Roles and privileges, 5 points: VERIFIED
- **Implementation**: tables `roles`, `permissions`, `role_permissions`, `memberships`, `event_organizers`; `backend/src/Access.php`.
- **How it works**: a role belongs to a person *in one organization*. The organizer of an event manages it without being an administrator. The server checks every action.
- **By hand**: Feriel has the edit button on IEEEXtreme 21 and not on the SMA JE Job Fair. **Test**: the API refused Feriel's request to cancel an event organized by someone else; PHP tests cover members, leaders, organizers and outsiders.
- **Demonstrate**: open these two events one after the other, then log in as Yosr, administrator. **Evidence**: screenshot 06.

### 8. Local persistence, 5 points: VERIFIED
- **Implementation**: `data/GatherDb.java` (`SQLiteOpenHelper`), `data/Table*.java`, `data/SyncQueue.java`; pictures as files (`util/Images.java`); session in `SharedPreferences`.
- **By hand**: data read and changed in airplane mode; session kept after a restart of the phone. **Test**: `SyncTest` (offline work, database upgrade that keeps unsent changes).
- **Demonstrate**: airplane mode, then finish a task. **Evidence**: screenshot 15.

### 11. PHP/MySQL backend, 10 points: VERIFIED
- **Implementation**: entry points in `backend/public/api`, rules in `backend/src`, 23 tables in `database/schema.sql`. PDO with prepared statements, JSON, transactions.
- **Test**: 135 checks with real HTTP requests on a real MariaDB database.
- **Demonstrate**: `http://localhost/gather/api/health.php`, then the table `tasks` in phpMyAdmin before and after a task is finished. Explanation: `docs/API.md`, `docs/DATABASE.md`.

### 12. Synchronization, 10 points: VERIFIED
- **Implementation**: `data/Actions.java`, `sync/SyncManager.java`, `ApiClient.java`, `SyncJob.java`; `sync_push.php`, `sync_pull.php`; table `processed_operations`, columns `version`.
- **How it works**: send the queue in order, then download the current state. An action sent twice is executed once. An old `version` causes a conflict, and the user chooses.
- **By hand**: a task was finished in airplane mode; the app announced one waiting change; it was sent when the network returned; the row changed from `todo` to `done` in MariaDB. **Test**: `SyncTest` (sent once, conflict, refusal).
- **Demonstrate**: airplane mode, finish a task, open Synchronization, network back. **Evidence**: screenshot 15.

### 13. Profiles and preferences, 5 points: VERIFIED
- **Implementation**: `ui/ProfileFragment`, `ProfileEditActivity`, `PreferencesActivity`; tables `users`, `user_preferences`, `images`.
- **By hand**: profile picture changed, language changed. **Test**: PHP "profile updated" and "preferences updated"; `SyncTest` (picture kept after a new login).
- **Demonstrate**: Profile, change the picture; Preferences, change the reminder. **Evidence**: screenshot 11.

### 14. Sorted and filtered data, 5 points: VERIFIED
- **Implementation**: `ui/lists/ListScreen.java` (search, filters, sort), `MyEventsFragment` (two independent filters), `TasksFragment`.
- **By hand**: event and task filters, sort by priority, search of a member and of a task. **Test**: `JourneyTest`, `RulesTest`.
- **Demonstrate**: Tasks > Late > Done, then sort by priority. **Evidence**: screenshots 08 and 10.

## Bonus criteria

### 15. GPS, 5 points: VERIFIED with a simulated position
- **Implementation**: `util/Gps.java` (`LocationManager`), `ui/EventEditActivity` ("Use my current position"), `ui/EventActivity` (`showDistance`).
- **By hand**: permission asked, position found, then "2.0 km from you" on the event page. The emulator's position is simulated; no real satellite signal was used.
- **Demonstrate**: emulator menu (three dots) > Location > set a point. In the event, Edit > Use my current position, then go back without saving. **Evidence**: video segment 9.

### 16. Implicit intents, 5 points: VERIFIED for maps and share
- **Implementation**: `ui/EventActivity` (`geo:` and calendar), `ui/BaseActivity` (`share`), `ui/lists/ResourcesFragment` (web link).
- **By hand**: Google Maps opened with a marker on "Computer labs, ISG Tunis"; the share sheet opened with the text of the event.
- **Limits**: a web link opens Chrome, but Chrome shows its own welcome page on this emulator, so the website was not seen. The calendar asks for a Google account: no entry was created.
- **Demonstrate**: Directions, then Share. **Evidence**: screenshot 14. Open Chrome once before the demo if you want to show a web link.

### 17. Multimedia, 5 points: VERIFIED with the virtual camera
- **Implementation**: `ui/ImagePicker.java` (camera and gallery), `util/Images.java`, `image_upload.php`, `image.php`.
- **By hand**: photo taken with the emulator's virtual camera and shown in the profile and on the dashboard. The gallery was checked earlier the same day with the debug build. **Test**: `SyncTest` (upload, download, offline picture).
- **Demonstrate**: Profile > camera button > Take a photo. **Evidence**: screenshot 11.

### 18. Notifications, 5 points: VERIFIED
- **Implementation**: `notify/Notifier.java`, `Reminders.java` (`AlarmManager`), `ReminderReceiver.java`, `sync/SyncJob.java`.
- **By hand**: an announcement published by Yosr produced an Android notification for Feriel, and a tap opened it. An event reminder was shown by its alarm, and a tap opened the event. **Test**: `SyncTest` (reminder for organizers and participants).
- **Limit**: local notifications, shown after a synchronization. There is no push server.
- **Demonstrate**: publish an announcement as Yosr on a second session, then open GATHER as Feriel. **Evidence**: screenshot 13.

## Found and corrected during this audit

| Problem | Correction |
|---|---|
| The reminder was planned for the organizers of an event, but shown only to participants | One condition in `ReminderReceiver.java`; new test; seen on the emulator |
| The release build was refused: an attribute was missing in `network_security.xml` | The attribute is now written, with the same behavior as before |

## Test results

| Suite | Earlier baseline | Today | Failed |
|---|---|---|---|
| PHP/MariaDB server | 102 | **135** | 0 |
| Java unit tests | 9 | **13** | 0 |
| Emulator tests | 10 | **17** | 0 |

All suites ran twice today: in the project, then in a separate copy of `submission/source`. The emulator tests use the debug build.

## Not tested

- A physical phone, a real camera and a real GPS signal.
- A calendar entry, and the display of a website in Chrome.
- The installation on a second computer.
- A conflict between two people was not replayed by hand today: it is covered by `SyncTest` and the PHP tests.
