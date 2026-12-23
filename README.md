<div align="center">

# Winter Arc

A lightweight, fully offline gym workout tracker for Android.

<a href="https://github.com/acaksoy/WinterArc/releases/latest/download/winter-arc.apk">
  <img src="https://img.shields.io/badge/Download_APK-7C3AED?style=for-the-badge&logo=android&logoColor=FFFFFF" alt="Download APK" height="56">
</a>

<sub>Android 9 or newer · about 4 MB · <a href="https://github.com/acaksoy/WinterArc/releases">all releases</a></sub>

<br><br>

<img src="docs/screenshots/plans_list.webp" width="200" alt="Workout plans">
<img src="docs/screenshots/workout_resting.webp" width="200" alt="Workout in progress with rest timer">
<img src="docs/screenshots/progress.webp" width="200" alt="Progress chart">
<img src="docs/screenshots/summary.webp" width="200" alt="Workout summary">
<img src="docs/screenshots/muscle_balance.webp" width="200" alt="Muscle balance radar chart">

</div>

## What it does

- **Plans.** As many as you like. Pick from a library of 223 exercises (barbell, dumbbell, machine,
  cable and bodyweight versions), each with a small figure showing the movement, or add your own.
  Give each its own sets (kg × reps) and rest time, and drag to reorder.
- **Workouts.** A running timer, every exercise open with its sets, and a check button that starts
  the rest countdown, which also runs in the notification. When the rest is over a loud call plays
  over your music at alarm volume, even with the screen locked or the phone on silent. Every checked
  set gets a small aura: green, blue, then red. Tap Edit to change the order.
- **Notes that stick.** "Seat on notch 4" stays with the exercise everywhere, editable mid-workout.
- **Records.** Best weight, best reps and volume per exercise across all plans. Beat one and a
  small toast at the top of the screen says which, and a spinning wheel replaces that set's number.
- **Muscle balance.** A radar chart shows which muscles a plan trains, counted in sets, and it
  updates as you edit. Across all your plans it points out pairs that are far apart, like much more
  back than chest. The exercise-to-muscle list is in [docs/muscle-map.md](docs/muscle-map.md).
- **Progress and history.** A chart per exercise (week / month / year / all time) and every saved
  workout.
- **Finish and adjust.** The end report shows total weight, new records, body parts trained and
  every change you made, by exercise. Then choose whether the plan takes the changes on.

## Private by design

Winter Arc has **no internet permission**: it cannot send anything anywhere. There are no accounts,
ads or analytics. Your data lives in a database on your phone. It is excluded from Google's cloud
backup, but moves with a direct phone-to-phone transfer.

## Install

1. On your phone, tap **Download APK** above (or download `winter-arc.apk` from
   [Releases](https://github.com/acaksoy/WinterArc/releases)).
2. Open the downloaded file. Android asks you to allow installing apps from your browser or file
   manager: allow it for that app only.
3. Open Winter Arc. On the first workout it asks to show notifications; allow it so the rest timer
   can show on the lock screen.

**Updating:** there are no automatic updates. Download the newest APK and install it over the old
one; your data stays. (Updates only install if signed with the same key as the version you have.)

## Build it yourself

Needs JDK 17 and the Android SDK (platform 37.2, build-tools 37.0.0).

```sh
./gradlew testDebugUnitTest   # unit, database and screenshot tests
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # minified release; signed if a key is configured
```

Every APK build is also copied to `builds/` with its version in the name (`winter-arc-1.6.0-debug.apk`).
The version is `APP_VERSION` in `app/build.gradle.kts`; the version code follows from it (1.6.0 → 10600).

Screenshots of every screen render on the JVM (no phone needed):
`./gradlew testDebugUnitTest -Proborazzi.test.record=true` writes them to `app/screenshots/`.

Releases are built by GitHub Actions when a `v*.*.*` tag is pushed. See
[docs/SIGNING.md](docs/SIGNING.md) for creating and storing the signing key.

## Under the hood

Kotlin, Jetpack Compose (Material 3), Room, Navigation; one activity, no dependency-injection
framework. Weights are stored as whole grams so 62.5 kg never turns into 62.49999. Records are
computed from your sets, never stored separately, so deleting a workout or a plan can't leave them
out of sync. The rest timer runs in a foreground service that only holds a wake lock while a rest
counts down.

```
app/src/main/java/io/github/acaksoy/winterarc/
  data/db      Room entities, DAOs, database (+ starter exercise library)
  data/repo    plans, workouts, stats
  domain       formatting, record rules, plan diff, progress math, muscle balance
  workout      foreground rest-timer service, sound + vibration
  ui           Compose screens and components (set aura, charts, record toast)
```

Adding artwork later: an exercise's `animAsset` field is reserved for an animated WebP in
`app/src/main/assets/exercises/`.

## License

Code: [MIT](LICENSE). Fonts, icons, libraries and the record animation keep their own terms; see
[third-party notices](app/src/main/assets/licenses/third-party-notices.txt). Fonts: Inter and Space Grotesk, SIL Open Font License 1.1
(text in [app/src/main/assets/licenses/fonts-OFL.txt](app/src/main/assets/licenses/fonts-OFL.txt)).
