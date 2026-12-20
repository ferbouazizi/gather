# Demo for the professor (about 8 minutes)

## Before

- [ ] If the demo events are in the past, refresh the data (README, "Refresh the demo data": it deletes the current data)
- [ ] `powershell -ExecutionPolicy Bypass -File scripts\start-gather.ps1 -Emulator`
- [ ] Open phpMyAdmin: http://127.0.0.1/phpmyadmin > `gather` > `tasks`
- [ ] Open the project in Android Studio and press Run, so that the app is installed. Answer "Allow" to its first question
- [ ] Log out of GATHER, so that the demo starts on the welcome screen

## During

| # | Do | Say | Rubric |
|---|---|---|---|
| 1 | Show the project tree in Android Studio | "Java, XML, SQLite on the phone; PHP and MySQL on the server" | Environment |
| 2 | Log in with a wrong password, then as feriel | "PHP checks a hashed password" | Login |
| 3 | Home: show the countdown moving | "A CountDownTimer, every second" | Timer |
| 4 | Home: accept the invitation of 3ZERO ISG, then Spaces: Committee leader here, Member there | "The role belongs to the membership, not to the person" | Roles |
| 5 | Events: "Events I Organise" on Upcoming, "Events I Attend" on Past | "Two relationships, two tables, two independent filters" | Presentation |
| 6 | Tasks: All, Current, Late, Done; then sort and search | "ListView with a custom adapter" | Presentation |
| 7 | Events > IEEEXtreme 21 | "The ProgressBar is calculated from finished tasks" | ProgressBar |
| 8 | Directions, then Share | "Implicit intents: Android chooses the app" | Bonus |
| 9 | Airplane mode on; tick "Find two volunteers to supervise the labs" | "Saved in SQLite, waiting in the queue" | SQLite |
| 10 | Profile > Synchronization | "Here is the waiting action" | SQLite |
| 11 | Airplane mode off, wait a few seconds, refresh phpMyAdmin | "The same row has changed in MySQL" | Sync, backend |
| 12 | Spaces > IEEE > Organization Memory | "The history stays when leaders leave" | Core features |
| 13 | Profile: change the picture (Take a photo). IEEEXtreme 21 > pencil: Use my current position | "GPS and camera" | Bonus |
| 14 | Profile > Preferences: reminder, language | "Stored on both sides" (the reminder; Android keeps the language) | User data |

## If something goes wrong

- The app says the server does not answer: run `start-gather.ps1` again. Everything already on the phone still works.
- No Internet in the room: only Maps needs it. The server is on your own computer.
- "Add to calendar" asks for a Google account on the emulator: do not use it in the demo, use Share.
- The emulator does not start: open Android Studio > Device Manager > `gather`.
