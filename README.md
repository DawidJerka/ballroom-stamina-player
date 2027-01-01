# Ballroom Stamina Music Player

[![Android CI](https://github.com/DawidJerka/ballroom-stamina-player/actions/workflows/android-ci.yml/badge.svg?branch=master)](https://github.com/DawidJerka/ballroom-stamina-player/actions/workflows/android-ci.yml)

A native Android app for ballroom dancers preparing for competition rounds. Choose Standard or Latin, select the dances to practise, and set each dance's duration and tempo along with the break between dances.

## Project status

Choose one audio file with the Android document picker or leave the session silent. After a five-second countdown, each dance starts the track from the beginning. Media3 ExoPlayer loops short tracks and adjusts playback speed without changing pitch. Breaks are silent.

Pause and resume from the same position, skip between dances or repeat the session. Stop or use Android Back to return to setup. Leaving the app pauses the session. If the file cannot be played, resume without music or return to setup to select another track.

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

The unit tests use a virtual clock to verify timing without waiting through a real training session. GitHub Actions runs the checks on every push and on pull requests targeting `master`. Download the `android-reports` artifact from a workflow run to inspect available test and lint reports.
