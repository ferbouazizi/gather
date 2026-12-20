# Final submission report

Date: 2026-12-19

## Rubric

18 criteria checked one by one: 14 essential (100 points) and 4 bonus (20 points). None is missing. The limits of the bonus criteria
(simulated GPS position, virtual camera, calendar without an account) are written in [FINAL-RUBRIC-AUDIT.md](FINAL-RUBRIC-AUDIT.md). The grade belongs to the professor.

## Tests

| Suite | Passed | Failed |
|---|---|---|
| PHP/MariaDB server | 135 | 0 |
| Java unit tests | 13 | 0 |
| Emulator tests | 17 | 0 |

They ran in the project and again in a clean copy of the submitted source. In that copy, the 23 tables and the demo data were also created on an empty database, and the app compiled.

## APK

| | |
|---|---|
| File | `submission/GATHER-1.0.apk` |
| Version | 1.0 (`com.gather.app`), release build |
| Android | 8.0 minimum, target Android 16 |
| Size | 5.9 MB |
| Signature | Valid (APK Signature Scheme v2), own key `CN=GATHER` |
| Checked | Installed, launched and used on the emulator |

The private key is in `android/keystore/`. It is ignored by git and is **not** in `submission`. Keep a private copy: without it, a future version cannot update this APK.

The emulator currently has the *debug* version of the same code, so that Run in Android Studio works. To install the submitted APK there, uninstall GATHER first: Android refuses to replace an app signed with another key.

## Contents of `submission`

| Element | State |
|---|---|
| `README.md` | For the professor, in French: architecture, installation, accounts |
| `GATHER-1.0.apk` | Ready |
| `source/` | Android, PHP, database, scripts and technical documentation |
| `screenshots/` | 15 real captures and `INDEX.md` |
| `video/GATHER-demo-sans-narration.mp4` | Ready, but **silent** |

`scripts/make-submission.py` creates the folder again and stops if it finds a password, a key, a temporary file or a broken link. Last run: nothing found.

## Screenshots

01 login, 02 registration, 03 dashboard, 04 organizations, 05 organization, 06 members and roles, 07 committees, 08 events organized and attended,
09 Timer and ProgressBar, 10 tasks and filters, 11 profile and photo, 12 Organization Memory, 13 notification, 14 location in Maps, 15 offline work.

## Video

- **Done**: a 10 min 02 s video with real recordings of the app, the real source code and French captions.
- **Not done**: your voice. No narrated video exists yet.
- Waiting times and typing are cut or accelerated. The text is in [VIDEO-SCRIPT.md](VIDEO-SCRIPT.md), the steps in [VIDEO-RECORDING-GUIDE.md](VIDEO-RECORDING-GUIDE.md).

## Documents

| Document | For |
|---|---|
| [FINAL-RUBRIC-AUDIT.md](FINAL-RUBRIC-AUDIT.md) | You: proof and demo for each criterion |
| [SUBMISSION-FORM.md](SUBMISSION-FORM.md) | You: texts to copy into the form |
| [VIDEO-SCRIPT.md](VIDEO-SCRIPT.md), [VIDEO-RECORDING-GUIDE.md](VIDEO-RECORDING-GUIDE.md) | You: narration |
| [DEFENSE.md](DEFENSE.md), [DEMO.md](DEMO.md) | You: oral defense |
| [TECHNICAL.md](TECHNICAL.md), [DATABASE.md](DATABASE.md), [API.md](API.md), [RUBRIC.md](RUBRIC.md), [START-HERE.md](START-HERE.md) | Professor (copied into `submission/source/docs`) |

## What remains for you

1. Record your voice over the video, and save it as `submission/video/GATHER-demo.mp4`. Remove the silent version from the folder.
2. Upload the folder `submission` (only this one) and set the sharing permissions.
3. Test both links in a private window.
4. Copy the texts of `SUBMISSION-FORM.md` into the form, add the links, and submit.

## Dates to remember

The demo dates are fixed. IEEEXtreme 21 is on 9 January 2027: after that day its countdown ends. If the defense is later, refresh the data as explained in the README.
