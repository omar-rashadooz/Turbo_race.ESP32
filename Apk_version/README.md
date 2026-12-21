# RASHADOOZ RACE — Android Edition

A refreshed Android edition of the Turbo Race project, built with native Java and Android Canvas.

## Features
- Main menu: Start, Garage, Settings, Quit, Developer Account.
- Six-lane perspective road with a lightweight pseudo-3D presentation.
- 16 cars with progressive power ratings and unlock prices.
- Five upgrade categories: Engine, Turbo, Chassis, Tires, Gearbox.
- Four upgrade levels per category.
- Coins, persistent wallet, selected car, unlocks, upgrades, and best score.
- Touch controls, nitro boost, collision feedback, and synthesized sound effects.
- Landscape immersive fullscreen mode.

## Build
Open the `Apk_version` directory in Android Studio and let Gradle sync.
Then run the `app` configuration or use:

```bash
gradle assembleDebug
```

The APK is generated under:

`app/build/outputs/apk/debug/`

## Notes
- This Android edition is a native implementation and does not require an ESP32 to run.
- The perspective road and vehicle scaling provide a lightweight pseudo-3D effect using Canvas.
- Sound effects are synthesized with Android `ToneGenerator`; no external audio assets are required.
- Player progress is stored locally with `SharedPreferences`.

## Package
`com.rashadooz.carrace`
