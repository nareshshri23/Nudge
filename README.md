# Stay on Target

Stay on Target is a simple Android productivity app for keeping daily tasks, goals, important dates, and notes in one place.

## Features

- **Today:** add tasks and mark them complete.
- **Goals:** add goals and track progress from 0% to 100%.
- **Dates:** save important dates.
- **Notes:** write and edit notes.
- Data is stored locally on the device using Room. There is no account or cloud sync.

## Requirements

- Android Studio
- Android SDK 35
- JDK 17

The app supports Android 8.0 (API 26) and later.

## Build and test

Open the project in Android Studio and let Gradle sync. To build the debug app and run unit tests from Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

You can install it on a connected device or emulator from Android Studio by selecting the `app` run configuration and clicking **Run**.

## Data and updates

App data stays on the device. Uninstalling the app removes its local data. Updating an installed copy requires installing a compatible build signed with the same signing key; uploading source code to GitHub does not update installed apps automatically.

## Project details

- Application ID: `com.example.stayontarget`
- Minimum SDK: 26
- Compile SDK: 35
- Target SDK: 34
# Nudge
