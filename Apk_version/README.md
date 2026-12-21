# CAR RACE - TURBO EDITION (Android)

A native Android port of the ESP32 car racing game, written entirely in **Java** with no external libraries. The game logic, physics numbers, sprites, colors, and HUD layout are the same as the ESP32 version, so both versions play the same.

The APK is built automatically by **GitHub Actions** on every push, so Android Studio is not required.

---

## Download the APK

1. Open the repository on GitHub and go to the **Actions** tab.
2. Open the latest run of **Build Android APK**.
3. Download the artifact named **CarRace-Turbo-apk** (it is a zip containing `CarRace-Turbo-debug.apk`).
4. Extract it on your phone and install the APK. Android will ask you to allow installing from this source the first time.

To publish the APK as a GitHub Release, create a tag that starts with `v`, for example `v1.0`. The workflow will attach the APK to a release automatically.

---

## Controls

| Control | Action |
|---------|--------|
| LEFT / RIGHT pads (bottom left) | Steer |
| TURBO button (bottom right, hold) | Turbo, uses nitro. The ring around the button shows the nitro level. |
| Pause button (top right) | Pause and resume |
| Tap on the title screen | Start the game |
| Tap on the game over screen | Play again |
| SOUND label (title screen, top right) | Turn sound on or off |
| Back button | Pause while playing, return to the title from game over, exit from the title |

Multi-touch is supported, so you can steer and hold turbo at the same time.

Keyboard and gamepad (for emulators or Bluetooth controllers):

| Key | Action |
|-----|--------|
| Arrow Left / A | Steer left |
| Arrow Right / D | Steer right |
| Arrow Up / W / Space / Gamepad A | Turbo (also starts the game) |
| Arrow Down / P / Gamepad Start | Pause |

---

## Gameplay

The rules are identical to the ESP32 version:

- Three lanes, each with its own traffic speed (left lane is the fastest).
- Obstacles: cars, and trucks from level 2. Passing one gives +10 points.
- Pickups: coins (+25 points) and nitro canisters (+35 nitro).
- Turbo multiplies speed by 1.55 and drains nitro at 34 per second. Nitro recharges at 11 per second and locks when empty until it reaches 25.
- Three lives. A crash causes an explosion, screen shake, a speed penalty, and 2 seconds of invincibility.
- A new level every 120 meters, with higher speed and denser traffic.
- Score = meters driven + 10 per car passed + 25 per coin.
- The best score is saved on the device.

Extras in the Android version: haptic feedback on crash, simple sound effects, auto-pause when the app goes to the background, and the screen stays on while playing.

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
        MainActivity.java   fullscreen immersive activity, lifecycle, key and back handling
        GameView.java       game loop thread, scaling, multi-touch and on-screen controls
        Game.java           all game logic and state (no drawing)
        Renderer.java       all drawing in 320x240 logical coordinates
        Sfx.java            sound effects through ToneGenerator (no audio files)
      res/                  strings, colors, adaptive launcher icon (vector)
```

The workflow file is located at the repository root: `.github/workflows/build-apk.yml`. GitHub only runs workflows from that exact location, so it must not be moved into `Apk_version`.

### How it works

- The game is drawn on a 320x240 logical screen, exactly like the ILI9341 display. `GameView` scales it uniformly to fit the phone screen and adds black bars when the aspect ratio differs.
- `Game` runs with delta time (`dt`), clamped to 50 ms, the same as the ESP32 sketch.
- The game loop runs on its own thread at about 60 frames per second. Shared state is protected with `synchronized` on the `Game` object.
- The on-screen controls are drawn after the game in real screen coordinates, so on wide phones they sit in the black bars beside the game.

---

## Building locally (optional)

Requirements: JDK 17, Android SDK with platform 34, and Gradle 8.9 or newer.

```
cd Apk_version
gradle assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/CarRace-Turbo-debug.apk`.

Alternatively, open the `Apk_version` folder in Android Studio and press Run.

---

## Notes

- Minimum Android version is 8.0 (API 26). Target and compile SDK are 34.
- The build produces a **debug** APK, which is signed with the standard Android debug key and can be installed directly. For Google Play you would need a release build signed with your own keystore.
- The app is locked to landscape orientation.
- No permissions are required.

---

## Troubleshooting

| Problem | Fix |
|---------|-----|
| The workflow does not appear in the Actions tab | Make sure the file is at `.github/workflows/build-apk.yml` in the repository root, and that Actions are enabled for the repository. |
| The workflow does not start on push | It runs on pushes to `main` or `master` and on tags starting with `v`. For other branches, run it manually with **Run workflow**. |
| Build fails with an SDK or license message | Re-run the job. The GitHub Ubuntu runners include the Android SDK, and Gradle downloads missing parts automatically. |
| Phone refuses to install the APK | Allow installation from unknown sources for the app you used to open the file, or uninstall an older version signed with a different key. |
| No sound | Check the SOUND setting on the title screen and the media volume of the phone. |
