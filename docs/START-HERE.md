# Start GATHER on Windows, step by step

Three files in `C:\DEVM\gather` do the work. Double-click them in File Explorer.

| File | What it does |
|---|---|
| `START-GATHER` | Starts the server, the database, the emulator, then opens the app |
| `OPEN-ANDROID-STUDIO` | Opens the project in Android Studio |
| `STOP-GATHER` | Stops the server and the database; your data stays |

Four words to know:

- **Server (Apache + PHP)**: the program on your laptop that answers the app.
- **Database (MariaDB)**: where the server keeps accounts, events and tasks.
- **Emulator**: an Android phone displayed in a window. Yours is named `gather`.
- **Android Studio**: the program for reading the code and installing the app on the emulator. You do not need it to *use* GATHER.

## Every day, and after shutting down the laptop

1. Press `Windows + E`, open `C:`, then `DEVM`, then `gather`.
2. Double-click **START-GATHER**. A black window opens. Wait for **DONE**; the emulator can take a few minutes.
3. Press any key to close that window. If another black window belongs to the emulator, leave it open.
4. Use GATHER in the phone window. If it asks you to log in, see the accounts below.

If the emulator is already open, do the same: START-GATHER notices it and does not open a second one.

## Before shutting down

1. Close the phone window with its X.
2. Double-click **STOP-GATHER** and wait for "GATHER server stopped".
3. Shut down Windows normally.

Tomorrow, double-click START-GATHER again. Accounts and data are still there.

## Demo accounts

The password is always `Gather2026` (capital G).

| E-mail | Use it to show |
|---|---|
| feriel@demo.gather.app | The main account: a committee leader who organizes two events (start with this one) |
| yosr@demo.gather.app | The administrator of IEEE ISG Student Branch |
| yassine@demo.gather.app | Committee leader in two organizations, simple member in two others |

On the login screen, type the e-mail and the password, then tap the login button.
To change account, log out in the app first. The other accounts are in the README.

## Open the project in Android Studio

1. Double-click **OPEN-ANDROID-STUDIO**.
2. The first time only, Android Studio asks some questions. The wording can vary:
   - Import settings: choose **Do not import settings**.
   - Share usage data: either answer is fine.
   - Setup wizard: choose **Next**, then **Standard**. The Android tools are already in
     `C:\Users\<you>\AppData\Local\Android\Sdk`; keep that folder if it is shown. Accept the licenses if asked.
3. If you see a welcome screen instead of the project, click **Open** and choose `C:\DEVM\gather\android`.
   Choose the `android` folder, not `gather`.
4. If it asks whether you trust the project, choose **Trust Project**.
5. Wait until the progress bar at the bottom right disappears. This is the "Gradle sync": Android Studio
   prepares the project. The first time can take several minutes and needs internet.
6. If it offers to upgrade the project or Gradle, ignore it: the current versions work.

## Launch the app with the Run button

Do this to install the app again, for example after changing the code or running the automated tests.

1. Double-click START-GATHER first, so the server and the emulator are ready.
2. In the bar at the top of Android Studio, check two boxes: one says **app**, the other is the phone and says **gather**.
   If it shows another phone, click it and choose **gather**.
3. Click the **green triangle** (Run), or press `Shift + F10`.
4. Wait. Android Studio builds the app, installs it, and opens it on the emulator.

Run closes and reopens GATHER on the emulator. It keeps your login and your data.
If Android Studio asks to **uninstall** the existing app, choose Cancel: uninstalling erases the changes not yet sent to the server.

Without START-GATHER, the emulator can also be started in Android Studio: **Device Manager** (phone icon on the right),
then the triangle next to **gather**. The server still needs START-GATHER.

## If something goes wrong

| What you see | What to do |
|---|---|
| "Port 80 is used by ..." | Close the program it names, then double-click START-GATHER again |
| "The server does not answer" in the app | Double-click START-GATHER again |
| "GATHER is not installed" | Open Android Studio and press Run |
| The emulator stays black or frozen | Close it, wait 10 seconds, double-click START-GATHER again |
| Run is grey | The Gradle sync is not finished: wait for the progress bar |
| Windows shows a blue warning on a file | **More info**, then **Run anyway**: these files are part of your project |

Do not run `setup-database.ps1 -Reset`: it deletes every account and all data. Do not run `test-all.ps1` before a demo: it removes the app.
