# Oral defense: likely questions

**What is the project?**
A workspace for student clubs. Its original part is the Organization Memory: what a club did stays available when its leaders leave.

**Why Java and XML, not Kotlin?**
They are the technologies of the course, and Android still supports them fully.

**Why both SQLite and MySQL?**
MySQL is shared by everyone. SQLite is a copy on the phone, so the app is fast and works offline.

**How does the app talk to MySQL?**
Never directly. The app sends JSON to PHP with `HttpURLConnection`; PHP checks it and uses MySQL. The database password therefore stays on the server.

**What happens without network?**
The change is saved in SQLite and added to `sync_queue` in one transaction. It is sent when the network returns.

**How do you avoid duplicates?**
Each action has a unique `op_id`. The server records it and does not execute it twice.

**And if two people edit the same thing?**
Each row has a `version`. If the version changed since I read it, the server answers "conflict" and the app asks me which version to keep.

**Where is the Timer?**
`CountDownTimer` in `ui/Countdown.java` for events, and `java.util.Timer` in `ui/HomeActivity.java`, which synchronizes every 60 seconds.

**Why stop the timers in `onStop`?**
Otherwise they keep working when the screen is hidden, use the battery and can keep a closed screen in memory.

**Where is the ProgressBar?**
For event preparation (finished tasks / all tasks), in Insights, and as a loading indicator at login and in lists.

**Why not AsyncTask, as in the course?**
Android has deprecated it. `util/Async.java` does the same: work in the background, then the result on the screen's thread.

**Why not call the network on the main thread?**
The screen would freeze, and Android stops it with `NetworkOnMainThreadException`.

**What is an adapter? What is `convertView`?**
The adapter turns each object into a row of the ListView. `convertView` is an old row that left the screen; we reuse it instead of creating a new one.

**How do you prevent SQL injection?**
Prepared statements with PDO: the SQL and the values are sent separately.

**How are passwords stored?**
`password_hash` (bcrypt). It cannot be reversed; `password_verify` compares at login.

**How do roles work?**
The role is in `memberships`, so it depends on the organization. `role_permissions` says what each role may do. PHP checks it for every action.

**What is the difference between organizing and attending an event?**
Two tables. `event_organizers` says who manages the event; `event_registrations` says who takes a place. Feriel organizes IEEEXtreme 21
and attends the job fair. An organizer can edit their own event without being an administrator.

**When is a task "current"?**
When it is not done and its deadline has not passed. Every task is exactly one of current, late or done; `RulesTest` proves it.

**Where are the profile pictures?**
In files, on the phone and on the server. The database only keeps the id of the picture.

**What if someone modifies the app to show the hidden buttons?**
The server still refuses the action.

**Explicit or implicit intent?**
Explicit: I name the Activity to open. Implicit: I describe an action (share, show a map) and Android proposes the apps.

**Why UUIDs and not AUTO_INCREMENT?**
A phone without network must create an id without asking the server.

**Tell us about a bug you fixed.**
Two people could take the last place of an event at the same moment. The row was locked, but the transaction still counted the places
from its older view of the data. We use `READ COMMITTED`, and a test makes two requests wait for the same row to prove it.

**What are the limits?**
It runs on a local server with HTTP. Each synchronization downloads everything the person may see: simple and reliable for clubs,
but a very large organization would need to download only the changes. Notifications are local: a closed app sees news at its next synchronization.

**What would you do next?**
Put the server online with HTTPS, send push notifications, and synchronize only the changes.

**Did you use AI?**
Follow your school's rules and answer honestly. Before the defense, open each file named on this page and make sure you can explain it.
