# RASHADOOZ RACE (Android)

The native Android version of the game, written entirely in **Java** with no external libraries. The APK is built automatically by **GitHub Actions**, so Android Studio is not required.

For the full description of the game, the 16 cars, parts, and screenshots, see the [main README](../README.md).

---

## Download the APK

1. Open the **Actions** tab on GitHub.
2. Open the latest run of **Build Android APK**.
3. Download the artifact **Rashadooz-Race-apk** (a zip containing `RashadoozRace-debug.apk`).
4. Extract it on the phone and install the APK. Android asks you to allow installing from that source the first time.

To publish the APK as a GitHub Release, create a tag that starts with `v`, for example `v1.0`.

---

## Screens and controls

| Screen | What it does |
|--------|--------------|
| Main menu | Start, Garage, Settings, Quit, Developer Account (opens the developer's GitHub profile) |
| Garage | Browse the 16 cars with the arrows, buy a car, select it, and upgrade its five parts |
| Settings | Sound effects, engine sound, volume, vibration, graphics quality, reset progress |
| Game | Steer with the two chevron pads, hold the turbo button, pause with the top-right button |
| Pause | Resume or return to the main menu |
| Game over | Score, coins earned, then Retry, Garage, or Menu |

The Back button pauses during a game, goes back in menus, and exits from the main menu. Keyboard and gamepad are supported for emulators and Bluetooth controllers.

---

## Project structure

```
Apk_version/
  settings.gradle
  build.gradle
  gradle.properties
  app/
    build.gradle
    src/main/
      AndroidManifest.xml
      java/com/rashadooz/carrace/
        MainActivity.java   fullscreen immersive activity, lifecycle, developer link, quit
        GameView.java       game loop thread, scaling, and touch handling for every screen
        Game.java           game logic: physics, traffic, coins, collisions, garage actions
        Renderer.java       all drawing: pseudo-3D scene, car sprites, HUD, menus
        Ui.java             button rectangles shared by drawing and touch handling
        Cars.java           16 car models, parts, prices, stat formulas
        Profile.java        saved coins, owned cars, upgrades, and settings (SharedPreferences)
        Sfx.java            synthesized sound effects and the engine loop
      res/                  app name and adaptive launcher icon (vector)
```

The workflow file is at the repository root: `.github/workflows/build-apk.yml`. GitHub only runs workflows from that location.

### How it works

- **Virtual resolution:** the game draws in a space that is always 360 units tall, with the width adapting to the phone's aspect ratio. `GameView` scales it to the real screen, so the layout fills any phone without black bars.
- **One layout, two uses:** `Ui` holds the rectangle of every button. `Renderer` draws from it and `GameView` uses the same rectangles to detect touches, so they always match.
- **World model:** `Game` works in world units (`x` across the road, `z` distance ahead) and has no drawing code. `Renderer` projects `(x, z)` into the 3D view.
- **Threads:** the game loop runs on its own thread at about 60 frames per second with a clamped delta time. State shared with touch events is protected with `synchronized` on the `Game` object. The engine sound has its own audio thread.
- **Persistence:** `Profile` stores coins, ownership, per-car upgrade levels, best score, and settings in `SharedPreferences`.
- **Sound:** `Sfx` builds all waveforms in memory at startup and plays them through `AudioTrack` (static tracks for effects, one streaming track for the engine).

---

## Building locally (optional)

Requirements: JDK 17, Android SDK with platform 34, and Gradle 8.9 or newer.

```
cd Apk_version
gradle assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/RashadoozRace-debug.apk`. You can also open the folder in Android Studio and press Run.

---

## Notes

- Minimum Android version is 8.0 (API 26). Target and compile SDK are 34.
- The build produces a **debug** APK signed with the standard debug key, so it installs directly. Publishing on Google Play needs a release build signed with your own keystore.
- The app is locked to landscape and requires no permissions.
- Progress (coins, cars, upgrades) is stored on the device. Clearing the app data or using **Reset progress** in Settings erases it.

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| The workflow does not appear in the Actions tab | Check that the file is at `.github/workflows/build-apk.yml` in the repository root and that Actions are enabled. |
| The workflow does not start on push | It runs on pushes to `main` or `master` and on tags starting with `v`. For other branches, run it manually with **Run workflow**. |
| Build fails with an SDK or license message | Re-run the job. GitHub's Ubuntu runners include the Android SDK. |
| The phone refuses to install the APK | Allow installs from unknown sources for the app you used to open the file, or uninstall an older version signed with a different key. |
| No sound | Check the Sound effects setting in the game and the media volume of the phone. |
| Game feels slow on an old phone | Set Graphics quality to LOW in Settings (this removes the speed lines). |
