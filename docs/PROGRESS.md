# GATHER - progress

Last update: 2026-12-19. This file says exactly what is true today.

## Completed and verified

| Item | How it was verified |
|---|---|
| Server: XAMPP 8.2.12, reachable only from this PC | Apache, MariaDB and phpMyAdmin answer; source code and passwords give HTTP 403/404 |
| Database: 23 tables; eight people and six organizations of ISG Tunis | Replacement rehearsed on a copy first; 12 consistency checks, 0 problem; the eight accounts logged in |
| PHP API, permissions, synchronization | 135 automated checks, 0 failed |
| Android app | 13 unit tests and 17 emulator tests, 0 failed |
| New design: colors, font, navigation, every screen | Main screens checked one by one on the emulator, in English and French |
| Events page: "Events I Organise" and "Events I Attend", independent filters | Automatic test and emulator |
| Tasks page: All, Current, Late, Done | Automatic tests and emulator |
| Profile picture: gallery, camera, replace, remove, kept after a restart | Emulator, files checked on the server; automatic test (also offline and after a new login) |
| An organizer manages their own events without being an administrator | PHP tests; Feriel refused on two events organized by others |
| Update of an installed app keeps its data and unsent work | Done on the emulator; automatic test |
| Offline work, conflict and choice of version | Network really cut on the emulator, then rows read in MariaDB; automatic test |
| GPS, directions, share, event pictures, notifications, reminder | Used again on the emulator on 19 December with the release APK (event pictures: 18 December and automatic test) |

Each rubric line is in [RUBRIC.md](RUBRIC.md), with the detailed proof in [FINAL-RUBRIC-AUDIT.md](FINAL-RUBRIC-AUDIT.md).

## Submission

- Ready: signed APK, 15 screenshots, source copy, professor README, form texts, silent video with French captions.
- **Not done: the narration of the video, the upload and the form.** See [FINAL-SUBMISSION-REPORT.md](FINAL-SUBMISSION-REPORT.md).

## Choices made during the redesign

- IEEE Education Week is in the past and the SMA JE Job Fair in the future, so that every filter shows something.
- The Job Fair is open to every student: Feriel attends it without being a member of SMA.
- Feriel leads the technical committee of IEEE and organizes two events, but is not an administrator. Yosr is.
- The database and the code from before the change are in `database/backups/2026-12-19-before-isg` (only on this computer).

## Problems found by the last tests, and fixed

| Problem | Correction |
|---|---|
| Two people could take the last place of an event at the same moment | Changes now use `READ COMMITTED`; a test makes both requests wait together |
| Logging out during a synchronization could crash the app | Logout waits for the synchronization and no longer closes the database under a screen; new test |
| After a language change, a list kept its old text | The text always follows the selected value |
| A person removed from an organization could still see a closed event they had registered for | An old registration no longer gives access; new check |
| Closing the session while a list of tasks was on the screen could crash the app | The list keeps its own copy of the user id |
| The reminder of an event was not shown to its organizers | They now receive it; new test |
| "Up to date" was shown while a conflict was waiting | Shown only when the queue is empty |

## Implemented but not completely tested

- Add to calendar: Google Calendar opens, but the emulator has no Google account, so no calendar entry was created.
- No physical phone was used, only the emulator (Android 16).
- The installation steps of the README were not replayed on a second PC.

## Blocked by your approval

- Nothing

## Not included, by choice

- Online hosting with HTTPS, and push notifications when the app is closed for a long time (see DEFENSE.md, limits).
