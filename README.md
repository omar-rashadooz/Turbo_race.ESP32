<p align="center">
  <img src="screenShots/logo.png" alt="Rashadooz Race logo" width="300">
</p>

<h1 align="center">RASHADOOZ RACE</h1>

<p align="center">
  A neon 3D endless street racer for Android, built entirely in Java with no external libraries.<br>
  Six lanes, a pseudo-3D chase camera, a 16-car garage, and five upgradeable parts per car.
</p>

---

## Table of Contents

1. [Screenshots](#screenshots)
2. [Features](#features)
3. [Download the APK](#download-the-apk)
4. [Controls](#controls)
5. [Game Mechanics](#game-mechanics)
6. [The Garage](#the-garage)
7. [Sound](#sound)
8. [How the 3D works](#how-the-3d-works)
9. [Repository Structure](#repository-structure)
10. [Building](#building)
11. [ESP32 Version](#esp32-version)
12. [Developer](#developer)

---

## Screenshots

The images are renders of the real game screens (produced by running the game's own drawing code), shown here at a 5:3 landscape phone screen.

<table>
  <tr>
    <td align="center"><img src="screenShots/menu.png" alt="Main menu" width="400"><br><sub>Main menu</sub></td>
    <td align="center"><img src="screenShots/gameplay_turbo.png" alt="Gameplay with turbo" width="400"><br><sub>Gameplay with turbo</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenShots/garage.png" alt="Garage" width="400"><br><sub>Garage: owned car and its upgrades</sub></td>
    <td align="center"><img src="screenShots/garage_locked.png" alt="Garage, locked car" width="400"><br><sub>Garage: a locked car ready to buy</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenShots/gameplay.png" alt="Gameplay" width="400"><br><sub>Level banner and steering</sub></td>
    <td align="center"><img src="screenShots/gameplay_crash.png" alt="Crash" width="400"><br><sub>Crash: explosion, shake and invincibility blink</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenShots/game_over.png" alt="Game over" width="400"><br><sub>Game over and coin reward</sub></td>
    <td align="center"><img src="screenShots/settings.png" alt="Settings" width="400"><br><sub>Settings</sub></td>
  </tr>
</table>

---

## Features

- **Start menu** with five entries: Start, Garage, Settings, Quit, and Developer Account (opens the developer's GitHub profile).
- **Six-lane highway** with a pseudo-3D chase camera, perspective road, neon edges, street lamps, a synthwave city skyline, and screen shake.
- **Garage with 16 cars**, ordered by power from a basic hatchback to the Rashadooz Prime.
- **Five parts per car** (Engine, Turbo, Chassis, Tires, Transmission), each with **four upgrade levels**, bought with coins.
- **Coin economy:** collect coins on the road, earn a bonus after every run, and spend them on cars and upgrades. Everything is saved on the device.
- **Traffic:** cars and trucks, with per-lane speeds, fair spawning (there is always an escape route), near-miss bonuses, and coin lines.
- **Turbo** with a limited nitro meter shown as a ring around the button.
- **Modern glass-style UI** with redesigned neon controls that adapt to any screen ratio.
- **Synthesized sound:** twelve sound effects plus a live engine sound that follows the speed. No audio files are shipped.
- **Settings:** sound effects, engine sound, volume, vibration, graphics quality, and reset progress.
- Haptic feedback on crashes, auto-pause when the app is backgrounded, keyboard and gamepad support.

---

## Download the APK

The APK is built automatically by GitHub Actions.

1. Open the **Actions** tab of this repository.
2. Open the latest run of **Build Android APK**.
3. Download the artifact **Rashadooz-Race-apk** and extract `RashadoozRace-debug.apk`.
4. Install it on an Android 8.0 or newer device (allow installing from the source you used to open the file).

Creating a tag that starts with `v` (for example `v1.0`) also publishes the APK as a GitHub Release.

---

## Controls

| Control | Action |
|---------|--------|
| Left / right chevron pads (bottom left) | Steer |
| Turbo button (bottom right, hold) | Boost, uses nitro. The ring shows the nitro level. |
| Pause button (top right) | Pause and resume |
| Back button | Pause in game, go back in menus, exit from the main menu |

Multi-touch is supported, so you can steer and hold turbo together. Keyboard and gamepad: arrow keys or A / D to steer, Up / W / Space / Gamepad A for turbo (or to start), Down / P / Start to pause.

---

## Game Mechanics

| Topic | Details |
|-------|---------|
| Lanes | 6 lanes, each with its own traffic speed (left lanes are faster). |
| Levels | A new level every 120 meters. Each level adds speed and denser traffic. |
| Turbo | Multiplies speed (about x1.35 to x1.67 depending on the Turbo upgrades). Nitro drains while boosting, recharges when idle, and locks at zero until it reaches 25 percent. |
| Pickups | Coins give 5 coins each (they come in lines of three). Nitro canisters give +35 nitro. |
| Scoring | Meters driven, plus 10 per car passed, plus 5 per near miss. |
| Crashes | You lose a life, the screen shakes, you lose speed, and you are invincible for 2 seconds. Chassis upgrades give extra lives (up to 5). |
| Coins | Coins collected go to your wallet immediately. After each run you also get a bonus of score / 10. New players start with 150 coins. |

---

## The Garage

The 16 cars are ordered by power. Each one has its own look, color scheme, and body style (hatchback to supercar with a rear wing and neon underglow on the top cars).

| # | Car | Tier | Stock power (HP) | Cruise speed | Price (coins) |
|---|-----|------|------------------|--------------|---------------|
| 01 | Rookie Hatch | Rookie | 80 | 170 | Free |
| 02 | City Zip | Rookie | 130 | 181 | 105 |
| 03 | Street Runner | Rookie | 180 | 192 | 300 |
| 04 | Urban Sedan | Rookie | 230 | 203 | 585 |
| 05 | Sport Coupe | Street | 280 | 214 | 960 |
| 06 | Drift King | Street | 330 | 225 | 1,425 |
| 07 | Hyper Hatch | Street | 380 | 236 | 1,980 |
| 08 | Road Phantom | Street | 430 | 247 | 2,625 |
| 09 | Night Viper | Pro | 480 | 258 | 3,360 |
| 10 | Storm GT | Pro | 530 | 269 | 4,185 |
| 11 | Apex Turbo | Pro | 580 | 280 | 5,100 |
| 12 | Thunder R | Pro | 630 | 291 | 6,105 |
| 13 | Vortex X | Legend | 680 | 302 | 7,200 |
| 14 | Blaze Hyper | Legend | 730 | 313 | 8,385 |
| 15 | Quantum S | Legend | 780 | 324 | 9,660 |
| 16 | Rashadooz Prime | Legend | 830 | 335 | 11,025 |

### Parts and upgrades

Every car has five parts, and every part has four upgrade levels. Upgrades are stored per car.

| Part | Effect per level |
|------|------------------|
| Engine | +14 cruise speed |
| Turbo | +0.06 boost multiplier, nitro drains 3 per second slower, nitro recharges 2 per second faster |
| Chassis | +9 steering speed, and an extra life at levels 2 and 4 |
| Tires | +200 steering grip, and you keep 5 percent more speed after a crash |
| Transmission | +22 acceleration |

Upgrade cost is `base cost x (level + 1) x (1 + 0.35 x car number)`, where the base costs are Engine 120, Turbo 150, Chassis 100, Tires 80, and Transmission 110. A maxed Rashadooz Prime reaches 1,070 HP, 5 lives, and a cruise speed of 391 before level bonuses.

---

## Sound

All sounds are generated in code when the app starts (sine, square, saw, and triangle waves plus filtered noise), so the project has no audio assets.

| Sound | When |
|-------|------|
| Click, back | Menu buttons |
| Coin | Collecting a coin |
| Nitro pickup | Collecting a nitro canister |
| Turbo whoosh | Turbo starts |
| Crash | Hitting a vehicle |
| Near miss | Passing a vehicle at close range |
| Level up | Reaching a new level |
| Game over | Last life lost |
| Buy, upgrade, deny | Garage purchases, upgrades, and failed attempts |
| Engine | Continuous, pitch follows speed, extra whine under turbo |

---

## How the 3D works

The game is a pseudo-3D (sprite scaling) renderer, in the style of classic arcade racers. The camera sits behind the car. Every object has a lane position `x` and a distance `z` ahead of the player, and is projected with:

```
s       = C / (z + C)                      depth scale
screenY = horizon + K * s
screenX = center + (x - roadCenter - camX) * XS * s
```

- The road, lane dashes, neon edges, lamps, and the ground grid are drawn as perspective strips from far to near.
- Cars, trucks, coins, and canisters are drawn from behind and scaled by `s`.
- The camera follows the player's lateral position partially, so the whole road sways as you steer.
- A haze band at the horizon blends distant traffic into the background.

The game is drawn in a virtual 360-unit-tall space that is scaled to the real screen, and the width adapts to the phone's aspect ratio.

---

## Repository Structure

```
.
├── README.md                  this file
├── README_ESP32.md            documentation of the ESP32 hardware version
├── car_race_turbo.ino         ESP32-S3 + ILI9341 version of the game
├── screenShots/               images used in the documentation
│   └── esp32/                 screenshots of the ESP32 version
├── .github/workflows/
│   └── build-apk.yml          builds the APK on GitHub Actions
└── Apk_version/               the Android game (Java)
    ├── README.md
    ├── settings.gradle, build.gradle, gradle.properties
    └── app/src/main/
        ├── AndroidManifest.xml
        ├── java/com/rashadooz/carrace/
        │   ├── MainActivity.java   fullscreen activity, lifecycle, developer link, quit
        │   ├── GameView.java       game loop, scaling, touch handling for every screen
        │   ├── Game.java           game logic and state
        │   ├── Renderer.java       all drawing, including the 3D scene and the UI
        │   ├── Ui.java             button layout shared by drawing and touch
        │   ├── Cars.java           16 cars, parts, prices and stat formulas
        │   ├── Profile.java        saved coins, cars, upgrades and settings
        │   └── Sfx.java            synthesized sounds and engine loop
        └── res/                    app name and adaptive launcher icon
```

---

## Building

**With GitHub Actions (no setup):** push to `main` or `master`, or run the workflow manually. The APK appears as an artifact of the run.

**Locally:** you need JDK 17, the Android SDK (platform 34), and Gradle 8.9 or newer.

```
cd Apk_version
gradle assembleDebug
```

The result is `app/build/outputs/apk/debug/RashadoozRace-debug.apk`. You can also open the `Apk_version` folder in Android Studio.

The app requires Android 8.0 (API 26) or newer, needs no permissions, and is locked to landscape.

---

## ESP32 Version

The project started as a hardware game for an ESP32-S3 with an ILI9341 screen and four buttons. That version is still here as `car_race_turbo.ino` and is documented in [README_ESP32.md](README_ESP32.md).

---

## Developer

Created by **Omar** (rashadooz). GitHub: [omar-rashadooz](https://github.com/omar-rashadooz). The in-game **Developer Account** button opens this profile.
