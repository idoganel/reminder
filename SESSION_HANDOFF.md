# Session Handoff

Project root: `c:\Users\ido42\Documents\Repos\reminder`

## What we did

- Decompiled the legacy APK and confirmed the app is a small local-only reminder app, not backend-dependent.
- Wrote recovery analysis in `RECOVERY_NOTES.md`.
- Started a fresh Android rebuild that tries to preserve the old simple feel.
- Created a new Android project scaffold with Kotlin, XML UI, Room, alarm scheduling, notifications, and boot restore.

## Important recovered legacy context

- Decompiled output is in `original-apk-decompiled/`
- Original package: `com.aspartame.RemindMe`
- Original app features recovered from code/screenshots:
  - one-time reminders
  - periodic reminders
  - timer/date/time entry
  - local SQLite storage
  - `AlarmManager`
  - reboot restore
  - notification-based reminder firing
- Screenshots matched the recovered UX closely.

## New project files created

### Root config

- `settings.gradle.kts`
- `build.gradle.kts`
- `gradle.properties`
- `.gitignore`
- `README.md`

### App module

- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`

### Data layer

- `app/src/main/java/com/aspartame/remindme/data/ReminderEntity.kt`
- `app/src/main/java/com/aspartame/remindme/data/ReminderDao.kt`
- `app/src/main/java/com/aspartame/remindme/data/ReminderDatabase.kt`

### Scheduling/receivers

- `app/src/main/java/com/aspartame/remindme/scheduler/RepeatType.kt`
- `app/src/main/java/com/aspartame/remindme/scheduler/ReminderScheduler.kt`
- `app/src/main/java/com/aspartame/remindme/receiver/ReminderAlarmReceiver.kt`
- `app/src/main/java/com/aspartame/remindme/receiver/BootReceiver.kt`

### UI

- `app/src/main/java/com/aspartame/remindme/ui/MainActivity.kt`
- `app/src/main/java/com/aspartame/remindme/ui/ReminderEditorActivity.kt`
- `app/src/main/java/com/aspartame/remindme/ui/ReminderListAdapter.kt`

### Layout/resources

- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout/activity_reminder_editor.xml`
- `app/src/main/res/layout/item_reminder.xml`
- `app/src/main/res/layout/dialog_number_picker.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/themes.xml`

## Key design intent

- Preserve the simple, direct feel of the original app.
- Keep UI minimal and readable.
- Modernize under the hood, not by turning it into a complicated app.

## Current blocker

Android Studio Gradle sync fails.

Error seen:

- `org.gradle.execution.TaskSelectionException: Task 'prepareKotlinBuildScriptModel' not found in project ':app'.`

I already tried downgrading plugin versions in `build.gradle.kts`:

- AGP from `8.8.2` to `8.5.2`
- Kotlin from `2.0.21` to `1.9.24`

But sync still fails.

## Why the next session should use MCP

- In this session, MCP resources/templates stayed empty, so I could not inspect Android Studio/Gradle directly.
- User says the Gradle MCP is now fixed in another session.
- Best next step is to use the new session’s Gradle MCP to inspect:
  - exact sync command being run
  - Gradle version
  - wrapper status
  - Studio/AGP compatibility
  - full stacktrace / build model request failure

## Likely next debugging targets

1. Check whether Android Studio expects wrapper files that do not exist yet.
   - There is currently no `gradlew`, `gradlew.bat`, or `gradle/wrapper/gradle-wrapper.properties` in the repo.
   - This may be a major factor.
2. Inspect the exact Gradle invocation from Studio.
3. Confirm Android Studio version and AGP compatibility.
4. If needed, add a proper Gradle wrapper and lock versions accordingly.
5. Then fix any compile issues in app code after sync succeeds.

## Potential code issues to review after sync works

- Notification flow is first-pass and may need refinement.
- Exact-alarm handling may need user-facing guidance/settings.
- Repeating reminder behavior is implemented in a simple form, not feature-complete vs original.
- No settings screen yet.
- UI is intentionally simple but not yet a pixel-faithful recreation.

## Suggested first prompt for next session

`Use the Gradle MCP to inspect why this Android Studio project at c:\Users\ido42\Documents\Repos\reminder fails sync with prepareKotlinBuildScriptModel not found in :app. Check whether the project is missing wrapper files or has an AGP/Kotlin/Studio mismatch, then fix the project so it syncs.`

## User preferences to preserve

- Wants to revive dad’s old app.
- Wants to keep the simple old UI feeling.
- AV does not like PowerShell scripts; prefer Android Studio UI or non-script approaches when possible.
