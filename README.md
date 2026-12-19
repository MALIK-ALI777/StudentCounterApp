# Student Counter Application

**Course:** Mobile Application Development — CS02310
**Assignment:** 04 — Firebase Cloud Firestore (Student Counter Application)
**University:** The University of Lahore, Department of Software Engineering
**Student:** Malik Ali Hassan
**GitHub Repository:** https://github.com/MALIK-ALI777/StudentCounterApp — ID: 70149553 — Section: W

## Objective

Design and develop an Android application that stores multiple student
records in Firebase Cloud Firestore. Every student receives a sequential
document ID (`Student-01`, `Student-02`, `Student-03`, ...), and the saved
records can be retrieved from Firestore and displayed in the app.

## Features

- XML input screen with `EditText` fields for **Student Name** and **Section**.
- **Save Student** button with input validation — empty fields are rejected
  with a clear error message and nothing is saved.
- Each record is stored in the `students` collection with fields `name`,
  `section` and `createdAt`, under a sequential document ID.
- **Persistent counter:** the next ID is stored in Firestore itself
  (`counters/studentCounter`, field `nextId`) and updated inside the same
  transaction that creates the student document. The sequence therefore
  continues correctly after the app is closed and reopened, and the counter
  only advances when a write succeeds.
- **View Students** screen that retrieves all documents from the `students`
  collection and displays each document ID, name and section in a list,
  sorted by ID. Empty-collection and read-failure cases show friendly
  messages.
- Success/failure messages after every save; the form is cleared after a
  successful save and disabled while saving to prevent duplicate records
  from double taps.

## Tools and Technologies

- Android Studio
- Java
- XML layouts
- Firebase Cloud Firestore (Firebase BoM 33.5.1)
- AndroidX AppCompat

## Setup Steps

1. Clone this repository and open the project in Android Studio.
2. Create a project in the [Firebase Console](https://console.firebase.google.com/).
3. In the Firebase project, add an **Android app** with the package name
   `com.malik.studentcounter`.
4. Download the generated **`google-services.json`** file and place it in the
   **`app/`** folder of this project (next to `app/build.gradle`).
   This file is intentionally **not** committed to GitHub — it is listed in
   `.gitignore`, and every developer must supply their own.
5. In the Firebase Console, open **Build → Firestore Database**, create the
   database, and start in **test mode** for development.
   > Test mode allows anyone to read and write the database for a limited
   > period. It is used here only for this assignment and is **not** suitable
   > for a production application, which would require authentication and
   > restrictive security rules (see `firestore.rules`).
6. Sync Gradle, then run the app on an emulator or a physical device with
   internet access.

## How the Sequential Counter Works

A counter kept only in an Activity variable would reset to `Student-01`
every time the app restarts and overwrite existing records. Instead, saving
runs as a Firestore **transaction**:

1. Read `counters/studentCounter` to get the next ID number.
2. Create `students/Student-XX` with the entered name and section.
3. Write the incremented counter back — in the same transaction.

All three steps succeed or fail together, so a failed save never consumes
an ID, and the sequence survives app restarts, reinstalls and device changes.

## Screenshots

> Replace the placeholder images below with real screenshots before submission.

| Input Screen | Saved Students Screen |
|---|---|
| ![Input screen](screenshots/input-screen.png) | ![Saved students screen](screenshots/students-screen.png) |

Firebase Console showing the `students` collection:

![Firebase Console](screenshots/firebase-console.png)

## Continuous Integration (GitHub Actions)

The workflow in `.github/workflows/android-ci.yml` runs on every push to
`main`: it restores `google-services.json` from the
`GOOGLE_SERVICES_JSON_B64` Actions secret (the file itself is never
committed), builds the debug APK, and runs the instrumented test in
`app/src/androidTest/` on an Android emulator. That test executes the four
assignment test cases against Cloud Firestore — empty-field validation,
saving Student-01 to Student-03, closing/reopening the app and saving
Student-04, and displaying the saved records — and captures screenshots
that are uploaded as workflow artifacts along with the APK and test reports.
