# RemindMe Rebuild

Modern Android rebuild of the original RemindMe app recovered from the legacy APK in this repo.

## Current status

The project has been scaffolded with:

- Kotlin + Android XML UI
- Room persistence
- home screen with the large simple "New Reminder" action
- reminder editor screen
- one-time and repeating reminder model
- alarm scheduling
- notification receiver
- boot restore receiver

This is the first rebuild pass. The layout is intentionally simple to preserve the feel of the original app.

## Open in Android Studio

1. Open this folder in Android Studio.
2. Let Android Studio create `local.properties` automatically.
3. If prompted, install:
   - Android SDK Platform 36
   - Android SDK Build-Tools 36.x
   - Android SDK Command-line Tools
   - Gradle support files requested by the IDE
4. Sync the project.
5. Run the app on a device or emulator with notifications enabled.

## Notes

- On newer Android versions, exact alarms may require manual user approval in system settings.
- Android 13+ also requires notification permission.
- Long-pressing the main "New Reminder" card starts with a repeating reminder preset, mirroring the spirit of the original app's long-press periodic flow.

## Next likely work

- bring the visual styling even closer to the screenshots
- add explicit settings screen for vibration / 24h clock / notification behavior
- refine periodic reminder editing
- add repeat-notification behavior for unacknowledged reminders
- add exact-alarm permission guidance in-app
