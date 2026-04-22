# RemindMe Recovery Notes

## What we recovered

The APK decompiled successfully with `jadx` into `original-apk-decompiled/`.

The recovered app is a small local-only Android reminder app. It does not depend on a backend API.

Core package:

- `com.aspartame.RemindMe`

Recovered source files:

- `RemindMe.java` - main screen with pending reminders list
- `SingleReminderActivity.java` - create/edit one-time reminder
- `PeriodicReminderActivity.java` - create/edit repeating reminder
- `ReminderReceiver.java` - alarm broadcast receiver
- `ReminderService.java` - notification/display handling
- `OnBootService.java` - restores alarms after reboot
- `DBadapter.java` - SQLite storage
- `DateParser.java` - date/time formatting helpers
- `SettingsActivity.java` - legacy preference screen

Recovered UI/resources:

- main screen
- single reminder form
- periodic reminder form
- timer dialog
- interval picker
- settings XML
- strings, icons, layouts

## Original behavior

The app supports:

- one-time reminders
- periodic reminders
- quick timer-based reminders
- manual date/time reminders
- optional description text
- vibration toggle
- notification sound selection
- 12h/24h clock display
- repeat notifications for unacknowledged one-time reminders
- reboot persistence for scheduled reminders

Data model:

- `singleReminder(time, description)`
- `periodicReminder(time, description, interval)`

Intervals:

- daily
- weekly
- monthly
- custom day/hour interval

## What the screenshots confirm

The screenshots match the decompiled resources and code:

- home screen with a large "New Reminder" action
- empty-state message: "No pending reminders"
- create reminder dialog with timer, date, time, description
- classic Android date/time picker dialogs
- timer dialog with hour/minute sliders

## Why the original app breaks on modern Android

The old code targets Android 1.5-era APIs (`minSdkVersion="3"`) and uses several patterns that modern Android no longer accepts or strongly discourages.

Main incompatibilities:

- `Notification` old constructor and `setLatestEventInfo()` are obsolete
- background `Service` startup from a broadcast is heavily restricted on modern Android
- exact alarms now require modern handling and may need `SCHEDULE_EXACT_ALARM`
- notification channels are required on Android 8+
- wake locks and `KeyguardLock.disableKeyguard()` are legacy/problematic
- `PreferenceActivity` + `addPreferencesFromResource()` is legacy
- `PendingIntent` flags need modern explicit mutability/update semantics
- boot-time restore needs modern receiver/service/work scheduling patterns
- dialog-themed activities and some deprecated lifecycle/database APIs should be replaced
- current code assumes the app can freely surface UI from notification flows in ways newer Android versions limit

## Good news

This is a very realistic rescue project because:

- there is no backend to reconstruct
- the app logic is small and understandable
- the screenshots and resources show the intended UX clearly
- the reminder scheduling rules are fully recoverable from source

## Recommended revival approach

Do not try to "patch the decompiled app" into a releasable modern APK.

Instead, build a new Android Studio project and port the behavior:

1. Recreate the data model using Room
2. Recreate scheduling using `AlarmManager` with modern exact-alarm handling
3. Replace the legacy receiver/service flow with a modern receiver + notification pipeline
4. Rebuild notifications with channels and proper actions
5. Rebuild settings using AndroidX preferences or Compose settings UI
6. Recreate the original UX, then improve only where helpful

## Suggested modern architecture

- Kotlin
- Android Studio Gradle project
- single-activity app or simple multi-screen app
- Room for reminders
- `AlarmManager` for scheduled events
- `BroadcastReceiver` for alarm delivery and boot restore
- notification channels
- Material 3 UI, while preserving the old flow

## Migration mapping

Legacy -> modern replacement

- `DBadapter` -> Room database + DAO
- `RemindMe` activity -> home screen showing upcoming reminders
- `SingleReminderActivity` -> reminder editor screen
- `PeriodicReminderActivity` -> repeating reminder editor screen
- `ReminderReceiver` -> modern broadcast receiver
- `ReminderService` -> notification builder / optional foreground path only if truly needed
- `OnBootService` -> boot receiver rescheduling all reminders
- `SettingsActivity` -> AndroidX preference screen or Compose settings

## Functional details we should preserve

- tap main action for one-time reminder
- long-press main action for periodic reminder
- description remains optional
- timer-based quick entry
- date/time-based entry
- daily / weekly / monthly / custom repeat
- list of pending reminders
- tap an existing reminder to edit/delete
- restore alarms after reboot
- repeat reminders when unacknowledged

## Risks / things to redesign carefully

- monthly repeat logic should be reviewed and tested around month-end dates
- exact alarm behavior varies by Android version and OEM
- notification repeat behavior should avoid becoming intrusive
- bringing the app to current Android may require a slightly different UX around notification taps and lock screen behavior

## Best next step

Create a brand-new Android Studio app in this repo and port the recovered behavior feature-by-feature, starting with:

1. reminder list
2. create one-time reminder
3. fire local notification at scheduled time
4. edit/delete reminder
5. periodic reminders
6. settings and reboot restore
