# Ballroom Stamina Music Player

[![Android CI](https://github.com/DawidJerka/ballroom-stamina-player/actions/workflows/android-ci.yml/badge.svg?branch=master)](https://github.com/DawidJerka/ballroom-stamina-player/actions/workflows/android-ci.yml)

A native Android app for ballroom dancers preparing for competition rounds. Choose Standard or Latin, select the dances to practise, and set each dance's duration and tempo along with the break between dances.

## Project status

Use a single audio file, train in silence or enable **Choose music by dance**. After a five-second countdown, each dance starts the track from the beginning. Media3 ExoPlayer loops short tracks and adjusts playback speed without changing pitch. Breaks are silent.

Pause and resume from the same position, skip between dances or repeat the session. Stop or use Android Back to return to setup. Locking the screen or pressing Home keeps the music and countdown running, including during breaks. Reopen the app to return to the current interval. Swiping the app away from Recents ends the session. If the file cannot be played, resume without music or return to setup to select another track.

## Music library

1. Enable **Choose music by dance** and open **Manage library**.
2. Select **Import audio** and choose one or more files. Tap a title to select one dance. Selecting another replaces the previous assignment. Choose **Unassigned** to clear it.
3. Return to setup. The app lists any selected dances that still need music.

Room stores file references and dance assignments locally. Removing a track leaves the original file intact. Each new session picks one track at random from each selected dance’s own pool. Going back to a dance or repeating the session keeps the same playlist.

## Dependency injection

Hilt provides a single Room database and library repository per app process. The training ViewModel connects to a shared controller. A MediaSessionService owns the countdown and creates the player for each run. A timed partial wake lock keeps the clock running through silent intervals and is released on pause or completion. Silent sessions skip player creation, and ending a session releases its player. JVM tests construct the ViewModels directly with a virtual clock and test doubles.

## Build and test

Use JDK 17 and Android SDK Platform 36. The app targets devices running Android 8.0 (API 26) or later.

Run the same checks as CI from the repository root.

```sh
bash ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On Windows, use PowerShell.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

After the build, JVM tests and lint pass, one Android 14 emulator runs both `LibraryDatabaseTest` and `BackgroundTrainingTest`. The latter plays a silent WAV file and verifies that training continues while the activity is stopped. Run both locally with a connected device or emulator.

```sh
bash ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.dawidjerka.staminaplayer.LibraryDatabaseTest,com.dawidjerka.staminaplayer.BackgroundTrainingTest
```

CI runs on pushes to `master` and pull requests targeting `master`. Changes limited to Markdown or `docs/` skip automatic runs. Use **Run workflow** in GitHub Actions to check another branch manually.

The `android-reports` and `instrumentation-reports` artifacts are retained for seven days.
