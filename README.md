<div align="center">

# ✦ Nexora

**Think. Organize. Create.**

A notes, tasks and reminders workspace for Android, built with Kotlin and Jetpack Compose.

![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Backend](https://img.shields.io/badge/backend-Firebase-FFCA28?logo=firebase&logoColor=black)

</div>

---

## Overview

Students often split their work across a notes app, a to-do list and a calendar. Nexora brings them together: structured notes, task planning and reminders, stored on the device and synchronized to the cloud.

## Screenshots

| Splash | Sign in | Home |
|:---:|:---:|:---:|
| <img src="docs/screenshots/splash.jpg" width="240"> | <img src="docs/screenshots/sign-in.jpg" width="240"> | <img src="docs/screenshots/home.jpg" width="240"> |
| **Folders** | **Editor** | **Templates** |
| <img src="docs/screenshots/folders.jpg" width="240"> | <img src="docs/screenshots/editor.jpg" width="240"> | <img src="docs/screenshots/templates.jpg" width="240"> |
| **Calendar** | **Task board** | **Dark mode** |
| <img src="docs/screenshots/calendar.jpg" width="240"> | <img src="docs/screenshots/board.jpg" width="240"> | <img src="docs/screenshots/dark-mode.jpg" width="240"> |

## Features

- **Block-based editor:** headings, bullet lists, to-dos, code, tables, images, undo and redo
- **Organization:** nested folders, categories, tags, pinning, archive and search
- **Productivity:** calendar tasks, task board, progress statistics, templates and reminders
- **Accounts:** email and Google sign-in, password reset, separate data per account
- **Offline use:** local storage first, with newest-edit-wins cloud synchronization
- **Design:** custom lavender theme with light and dark modes

## Architecture

```mermaid
flowchart TD
    UI[Jetpack Compose screens] --> VM[NotesViewModel]
    UI --> AUTH[Auth]
    VM --> ROOM[(Room database)]
    VM <--> FS[(Cloud Firestore)]
    VM --> ALARM[AlarmManager and notifications]
    AUTH --> FA[Firebase Authentication]
```

| Layer | Technology |
|---|---|
| Language | Kotlin, Coroutines, Flow |
| Interface | Jetpack Compose, Material 3 |
| Persistence | Room |
| Cloud | Firebase Authentication, Cloud Firestore |
| Build | Gradle 8.9, Android Gradle Plugin 8.7.3 |

### Project structure

```
app/src/main/java/com/nida/nexora/
├── MainActivity.kt      # Start-up, theme and sign-in routing
├── Auth.kt              # Authentication
├── NotesViewModel.kt    # Notes, tasks and synchronization
├── Reminders.kt         # Alarms and notifications
├── data/                # Room entities, queries and migrations
└── ui/                  # Screens, editor and theme
```

## Getting started

**Requirements:** Android Studio, JDK 17 or 21, and a device or emulator running Android 7.0 (API 24) or later.

1. Clone the repository.
   ```bash
   git clone https://github.com/nida-hyora/Nexora.git
   ```
2. Create a [Firebase](https://console.firebase.google.com) project and add an Android app with the package name `com.nida.nexora`.
3. Enable **Email/Password** and **Google** sign-in, and add your SHA-1 fingerprint.
4. Download `google-services.json` into the `app/` folder.
5. Create a Firestore database and publish the rules in `firestore.rules`.
6. Open the project in Android Studio, sync and run.

## Security

- Firestore rules limit each signed-in user to their own documents.
- Passwords are handled by Firebase Authentication and are not stored by the app.
- `google-services.json` is not included in this repository.

## Privacy

| Data | Where it is kept |
|---|---|
| Name, email and sign-in details | Firebase Authentication |
| Notes (text, tags, folders, reminder times) | On the device and in Cloud Firestore |
| Tasks and image files | On the device only |

- The app includes no advertising or analytics libraries.
- Cloud notes are **not end-to-end encrypted**; the owner of the Firebase project can read them.
- The local database is not encrypted by the app, and signing out does not erase it.
- Deleting a note replaces its cloud copy with a deletion marker.
- There is no in-app account deletion yet. Accounts and cloud data can be removed from the Firebase console.

Anyone who builds this project uses their own Firebase project and is responsible for the data stored in it.

## Testing

32 manual black-box test cases were executed on a physical Android device, and all passed. Automated tests are not yet included.

## Known limitations

- Tasks and image files are not synchronized
- Reminders do not survive a device restart
- Text formatting applies to a whole line

## Roadmap

- [ ] Sync tasks and images
- [ ] Restore reminders after restart
- [ ] Formatting for selected text
- [ ] Unit and UI tests
- [ ] In-app account and data deletion

## Author

**Nida Nadeem** · [@nida-hyora](https://github.com/nida-hyora)
Designed and developed as an independent project.

---

© 2026 Nida Nadeem. All rights reserved.
