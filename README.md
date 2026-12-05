# Nudge

Nudge is a simple Android productivity app for keeping daily tasks, goals, important dates, and notes in one place.

## Features

- **Today:** add tasks and mark them complete.
- **Tasks:** set a due date and time, add multiple alerts for a custom number of days before, choose a time for each alert, repeat reminders daily or weekly, and undo accidental deletions for five seconds.
- **Goals:** organize goals as short-term or long-term, track progress from 0% to 100%, and schedule daily or weekday reminders.
- **Dates:** save important dates and add multiple alerts for any chosen number of days before, with a separate time for each. Dates can repeat yearly.
- **Notes:** write and edit notes.
- Goal reminders include one online motivational quote per day when available, with an offline fallback.
- Data is stored locally on the device using Room. There is no account or cloud sync.

## Requirements

- Android Studio
- Android SDK 35
- JDK 17

The app supports Android 8.0 (API 26) and later.
Allow notifications when prompted. On Android 12 and later, grant **Alarms & reminders** access if you want reminders delivered as close as possible to their scheduled times; without it, Android may delay them.

If reminders arrive late, check that Nudge notifications are enabled, allow **Alarms & reminders** access, and set the phone's battery usage for Nudge to **Unrestricted** if the phone manufacturer is restricting background alarms.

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
