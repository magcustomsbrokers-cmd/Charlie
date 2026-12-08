# Creator Desk

A clean, offline Android app for content creators: save ideas, write hooks, schedule posts and track your progress.

## Features

- **Dashboard**: weekly posting goal with progress bar, week streak, idea/hook counts, quick actions, overdue and upcoming posts, and a content pipeline breakdown.
- **Ideas**: capture ideas with notes, platform, tags and a production stage (Idea, Scripting, Filming, Editing, Ready, Published). Filter by stage and pin favorites.
- **Hooks**: write video hooks in six styles with tap-to-use templates, a live word count and speaking-time estimate, favorites, and one-tap copy.
- **Calendar**: month view with dots for scheduled and posted content. Tap a day to see its posts, schedule new ones and tick them off as posted.
- **Search**: one search across idea titles, notes, tags, hooks and post captions.
- **Dark mode**: System, Light or Dark, plus optional wallpaper colors (Material You) on Android 12+.
- **Local storage**: everything is saved on the device with Room (SQLite). No account, no network.

Marking a post as posted counts it toward the weekly goal and moves its linked idea to Published.

## Tech

Kotlin · Jetpack Compose · Material 3 · Room · Navigation Compose · minSdk 26, targetSdk 35.

## Build and run

Open the `creator-desk` folder in Android Studio and press Run, or from a terminal:

```bash
cd creator-desk
./gradlew assembleDebug        # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # progress and streak tests
```

Every push that touches `creator-desk/` also builds the debug APK on GitHub Actions
(workflow **Creator Desk Android**). Download it from the run's **Artifacts** section and install it on a phone.

## Project layout

```
app/src/main/java/com/creatordesk/app/
  data/        Room entities, DAOs, database, repository, settings, progress math
  ui/          Navigation, theme, shared components
  ui/dashboard ui/ideas ui/hooks ui/calendar ui/search ui/settings
  util/        Date helpers
```
