# Ballroom Stamina Music Player

[![Android CI](https://github.com/DawidJerka/ballroom-stamina-player/actions/workflows/android-ci.yml/badge.svg?branch=master)](https://github.com/DawidJerka/ballroom-stamina-player/actions/workflows/android-ci.yml)

A native Android app for ballroom dancers preparing for competition rounds. Choose Standard or Latin, select the dances to practise, and set each dance's duration and tempo along with the break between dances.

## Project status

Use a single audio file, train in silence or enable **Choose music by dance**. After a five-second countdown, each dance starts the track from the beginning. Media3 ExoPlayer loops short tracks and adjusts playback speed without changing pitch. Breaks are silent.

Pause and resume from the same position, skip between dances or repeat the session. Stop or use Android Back to return to setup. Leaving the app pauses the session. If the file cannot be played, resume without music or return to setup to select another track.

## Music library

1. Enable **Choose music by dance** and open **Manage library**.
2. Select **Import audio** and choose one or more files. Tap a title to select one dance. Selecting another replaces the previous assignment. Choose **Unassigned** to clear it.
3. Return to setup. The app lists any selected dances that still need music.

Room stores file references and dance assignments locally. Removing a track leaves the original file intact. Each new session picks one track at random from each selected dance’s own pool. Going back to a dance or repeating the session keeps the same playlist.

## Dependency injection

Hilt provides a single Room database and library repository per app process. The training ViewModel receives a monotonic clock and a player factory. Silent sessions skip player creation, and ending a session releases its player. JVM tests construct the ViewModels directly with a virtual clock and test doubles.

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

GitHub Actions runs `LibraryDatabaseTest` in a separate job on an Android 14 emulator (API 34). Download `room-reports` for the HTML and XML results. To run the same test locally with a connected device or emulator, use the following command.

```sh
bash ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.dawidjerka.staminaplayer.LibraryDatabaseTest
```

The unit tests use a virtual clock to verify timing without waiting through a real training session. GitHub Actions runs the checks on every push and on pull requests targeting `master`. Download the `android-reports` artifact from a workflow run to inspect available test and lint reports.
