# CAR RACE - TURBO EDITION (ESP32 version)

> This document describes the original hardware version for the ESP32-S3 + ILI9341 display. The Android game **Rashadooz Race** is documented in the [main README](README.md) and in [Apk_version](Apk_version/README.md).

A fast, flicker-free, top-down endless car racing game for the **ESP32-S3** and a **320x240 ILI9341 TFT** display, controlled by four push buttons. Written in a single Arduino sketch (`car_race_turbo.ino`).

You steer a blue car down a three-lane highway, dodge cars and trucks, collect coins and nitro canisters, and survive as long as you can while the traffic gets denser and faster.

---

## Table of Contents

1. [Features](#features)
2. [Screenshots](#screenshots)
3. [Hardware Requirements](#hardware-requirements)
4. [Wiring](#wiring)
5. [Software Requirements](#software-requirements)
6. [Build and Upload](#build-and-upload)
7. [Running on Wokwi](#running-on-wokwi)
8. [Controls](#controls)
9. [How to Play](#how-to-play)
10. [Game Mechanics in Detail](#game-mechanics-in-detail)
11. [Screen Layout](#screen-layout)
12. [Code Architecture](#code-architecture)
13. [Tunable Constants](#tunable-constants)
14. [Memory Usage](#memory-usage)
15. [Serial Debug Output](#serial-debug-output)
16. [Troubleshooting](#troubleshooting)
17. [Known Limitations](#known-limitations)
18. [Ideas for Extension](#ideas-for-extension)

---

## Features

- Flicker-free rendering using an off-screen 16-bit frame buffer for the road area, pushed to the display in a single burst each frame.
- Hardware SPI at 40 MHz (not software SPI), which is much faster than the bit-banged constructor.
- Time-based physics (delta time), so the game speed does not depend on how long a frame takes to draw.
- Smooth steering with acceleration and inertia instead of instant jumps.
- Turbo mode powered by a limited nitro meter that drains while in use and recharges when idle. The meter locks when empty and unlocks at 25 percent.
- Three lives, with a crash effect: particle explosion, screen shake, speed penalty, and two seconds of blinking invincibility.
- Multiple road objects: cars, trucks, spinning coins, and nitro canisters.
- Fair traffic generation: each lane has its own traffic speed, vehicles in the same lane never overlap, and the three lanes are never all blocked at once.
- Progressive difficulty with levels, a level banner, faster base speed, and denser traffic.
- Persistent high score stored in flash using the `Preferences` library.
- Clean state machine with title, playing, paused, and game over screens. Static screens are drawn once, not every loop.
- Debounced buttons with one-shot press events.
- Side HUD panels that redraw only the values that changed.
- Serial debug messages for crashes, level-ups, and game results.

---

## Screenshots

The images below are renders of the game screens at 320x240, scaled up 3x. They were produced with a port of the same drawing code and colors used in the sketch.

### Title screen

Shows the game title, the controls, the saved best score, and a blinking start prompt.

<p align="center">
  <img src="screenShots/esp32/title_screen.png" alt="Title screen" width="480">
</p>

### Gameplay with turbo active

Score 421 at level 3, with the nitro meter draining (cyan bar), exhaust flames behind the player car, speed streaks on the road, two vehicles in traffic, a coin to collect, and two of three lives remaining.

<p align="center">
  <img src="screenShots/esp32/gameplay_nitro.png" alt="Gameplay with turbo active" width="480">
</p>

### Game over screen

Final score 593, a new best score, and a summary of the distance driven and cars passed.

<p align="center">
  <img src="screenShots/esp32/game_over.png" alt="Game over screen" width="480">
</p>

---

## Hardware Requirements

| Component | Details |
|-----------|---------|
| Microcontroller | ESP32-S3 (for example ESP32-S3-DevKitC-1) |
| Display | ILI9341 TFT, 320x240, SPI interface |
| Buttons | 4 momentary push buttons (UP, DOWN, LEFT, RIGHT) |
| Wires | Jumper wires and a breadboard |

No external resistors are needed for the buttons because the internal pull-up resistors are used.

---

## Wiring

### Display (ILI9341)

These pins are the default FSPI pins of the ESP32-S3.

| ILI9341 Pin | ESP32-S3 GPIO |
|-------------|---------------|
| CS | 10 |
| RST | 8 |
| DC (D/C) | 9 |
| MOSI (SDI) | 11 |
| SCK | 12 |
| MISO (SDO) | 13 |
| VCC | 3V3 |
| GND | GND |
| LED (backlight) | 3V3 |

### Buttons

Each button connects between its GPIO and **GND**. The sketch enables `INPUT_PULLUP`, so a pressed button reads LOW.

| Button | ESP32-S3 GPIO |
|--------|---------------|
| UP | 1 |
| DOWN | 2 |
| RIGHT | 3 |
| LEFT | 4 |

If you use different pins, change the `#define` lines at the top of the sketch. When using non-default SPI pins, the call `SPI.begin(TFT_SCK, TFT_MISO, TFT_MOSI, TFT_CS)` in `setup()` routes the hardware SPI to them.

---

## Software Requirements

- Arduino IDE 2.x (or PlatformIO)
- ESP32 board package by Espressif (Arduino-ESP32 core)
- Libraries:
  - **Adafruit GFX Library**
  - **Adafruit ILI9341**
- Built-in with the ESP32 core (no install needed): `SPI`, `Preferences`

---

## Build and Upload

1. Install the ESP32 board package from the Boards Manager.
2. Install the two Adafruit libraries from the Library Manager (installing Adafruit ILI9341 will also ask for its dependencies, accept them).
3. Select your board (for example **ESP32S3 Dev Module**).
4. Open `car_race_turbo.ino`.
5. Connect the board, select the correct port, and click Upload.
6. Optionally open the Serial Monitor at **115200 baud** to see debug messages.

---

## Running on Wokwi

1. Create a new ESP32-S3 project.
2. Add these lines to `libraries.txt`:

   ```
   Adafruit GFX Library
   Adafruit ILI9341
   ```

3. Paste the sketch into `sketch.ino`.
4. In `diagram.json`, add an ILI9341 display and four push buttons, and connect them exactly as listed in the [Wiring](#wiring) section. The other side of each button goes to GND.
5. Press Start Simulation.

Note: the simulation may run slower than real hardware. The game clamps the time step to 50 ms per frame, so on a very slow simulation the game will appear in slow motion rather than breaking.

---

## Controls

| Button | Action |
|--------|--------|
| LEFT | Steer left |
| RIGHT | Steer right |
| UP (hold) | Turbo (uses nitro) |
| DOWN | Pause and resume |
| UP (title screen) | Start the game |
| UP (game over screen) | Play again |

Pressing LEFT and RIGHT together cancels out and the car keeps no lateral input.

After a game starts, turbo is disabled until you release UP once. This prevents the button press that started the game from accidentally triggering turbo.

---

## How to Play

- Stay on the road and avoid hitting other vehicles.
- Pass cars and trucks to earn points.
- Collect gold coins for bonus points.
- Collect green **N** canisters to refill the nitro meter.
- Hold UP to boost your speed. Higher speed means more distance and more points, but also less reaction time.
- You have three lives. When the last life is lost, the game ends and your score is compared to the saved best score.

---

## Game Mechanics in Detail

### Road and lanes

The road is 180 pixels wide and has three lanes of 60 pixels each. Lane dashes and red/white rumble strips along the edges scroll with your speed to give a sense of motion.

### Traffic speed per lane

Each lane has a fixed traffic speed (in pixels per second):

| Lane | Traffic speed |
|------|---------------|
| Left (fast lane) | 85 |
| Middle | 60 |
| Right (slow lane) | 38 |

Objects move down the screen at `your speed - lane speed`. Because every object in a lane shares the same speed, vehicles in the same lane keep their spacing and never overlap.

### Objects

| Object | Size | Effect |
|--------|------|--------|
| Car | 30x45 | Obstacle. Random body color. Passing it gives +10 points. |
| Truck | 34x74 | Obstacle. Appears from level 2. Passing it gives +10 points. |
| Coin | 16x16 | Collect for +25 points. Spins as it moves. |
| Nitro canister | 16x22 | Collect for +35 nitro (maximum 100). |

Spawn selection (random roll from 0 to 99):

| Roll | Result |
|------|--------|
| 0 to 9 | Nitro canister if nitro is below 75, otherwise a coin |
| 10 to 21 | Coin |
| 22 to 44 | Truck (only from level 2, otherwise falls through to car) |
| 45 to 99 | Car |

### Spawn fairness rules

- A new object is only placed in a lane if no other object in that lane is still within the top 70 pixels.
- A new obstacle is only placed if at least one of the other two lanes has no obstacle in the upper part of the screen, so there is always an escape route.
- If no valid lane exists, the spawn is retried after a short distance instead of being skipped for a full gap.
- The first spawn is delayed so you have time to accelerate at the start.

### Speed and levels

- Level increases every **120 meters** (`distance / 20` pixels per meter).
- Base speed is `150 + 18 * (level - 1)` pixels per second, capped at level 11 (330 px/s).
- Turbo multiplies the target speed by **1.55**.
- Speed changes gradually: acceleration of 170 px/s squared and braking of 300 px/s squared.
- Spawn gap (in scrolled pixels) is `235 - 13 * level`, with a minimum of 100, plus a random 0 to 70.
- The speed shown on the HUD is `pixels per second * 0.6`, displayed as km/h.

### Nitro and turbo

| Property | Value |
|----------|-------|
| Maximum | 100 |
| Drain while turbo is active | 34 per second |
| Recharge while not in turbo | 11 per second |
| Lock when empty | Yes, turbo is disabled |
| Unlock threshold | 25 |
| Pickup bonus | +35 |

While turbo is active, flames appear behind the car, speed streaks appear on the road, and lateral steering speed is slightly higher (215 px/s instead of 185 px/s).

### Steering

Steering uses a target velocity with acceleration (1600 px/s squared), so the car eases into and out of lateral motion. Hitting the road edge stops the lateral velocity.

### Crash handling

When you hit an obstacle (and are not invincible):

- You lose one life.
- A particle explosion appears at the car.
- The screen shakes for 0.4 seconds.
- Your speed is multiplied by 0.55, with a minimum of 110 px/s.
- You become invincible for 2 seconds and the car blinks. Obstacles pass through you during this time.
- The object you hit is removed.

If that was your last life, the car disappears, the road slows to a stop over about 0.9 seconds, and then the game over screen is shown.

### Scoring

```
score = (distance in meters) + (10 x cars and trucks passed) + (25 x coins collected)
```

The best score is saved to flash whenever you beat it. On the HUD the displayed score is capped at 99999 to fit the panel.

---

## Screen Layout

The 320x240 display is split into three regions:

```
+--------+------------------------+--------+
|  LEFT  |                        | RIGHT  |
|  HUD   |      ROAD (180x240)    |  HUD   |
|        |      x = 70 to 250     |        |
| score  |                        | speed  |
| best   |                        | lives  |
| level  |                        | nitro  |
+--------+------------------------+--------+
 0     69 70                   249 250    319
```

- The road region is rendered into an off-screen canvas and pushed to the display every frame.
- The side panels are drawn directly to the display and only the changed values are redrawn.

---

## Code Architecture

### State machine

```
S_TITLE  ->  S_PLAY  <->  S_PAUSE
                |
                v
             S_OVER  ->  S_PLAY
```

- **S_TITLE:** Draws the title screen once, blinks the "PRESS UP TO START" text using `millis()`.
- **S_PLAY:** Fixed-interval update and render loop.
- **S_PAUSE:** Draws a pause box over the road area. The next frame after resuming repaints the whole road.
- **S_OVER:** Draws the game over screen once. A 700 ms delay prevents an old button press from restarting instantly.

### Main loop

Every loop iteration:

1. Update all four debounced buttons.
2. Run the logic for the current state.
3. In `S_PLAY`, when at least `FRAME_MS` (20 ms) has passed since the last frame:
   - Compute `dt` in seconds, clamped to a maximum of 0.05.
   - Call `updateGame(dt)`.
   - Call `renderFrame()` to draw into the canvas.
   - Call `pushCanvas()` to send the canvas to the display.
   - Call `updateHud()` to redraw changed HUD values.

The actual frame rate is limited by how fast the display transfer finishes.

### Rendering pipeline

1. Fill the canvas with the asphalt color.
2. Draw scrolling rumble strips and edge lines.
3. Draw scrolling lane dashes.
4. Draw turbo speed streaks (if turbo is active).
5. Draw all active objects.
6. Draw the player car (with exhaust flames if turbo is active, and blinking during invincibility).
7. Draw particles.
8. Draw the level banner (if active).
9. Push the whole canvas to the display with one address window and one pixel write:

```cpp
tft.startWrite();
tft.setAddrWindow(ROAD_X, 0, ROAD_W, ROAD_H);
tft.writePixels(canvas->getBuffer(), (uint32_t)ROAD_W * ROAD_H);
tft.endWrite();
```

Screen shake is implemented by adding a random offset to every drawn element inside the canvas, so it never leaves stale pixels on the display.

### Main data structures

| Structure | Purpose |
|-----------|---------|
| `Obj` | A road object: type, lane, position, size, color, active flag |
| `Particle` | An explosion or pickup spark: position, velocity, life, color |
| `Button` | Debounced button with `down()` state and one-shot `pressed()` event |
| `State` enum | Title, play, pause, game over |
| `ObjType` enum | Car, truck, coin, nitro |

Pools are fixed-size (8 objects, 40 particles), so there is no dynamic allocation during gameplay.

### Button handling

Each button samples the pin every loop and accepts a new state only after it has been stable for 12 ms. `down()` returns the current stable state, and `pressed()` returns true once per press and then clears itself.

### Drawing functions

Sprite functions take an `Adafruit_GFX&` reference, so the same code can draw to the canvas or directly to the display (the title screen draws the car straight to the display).

---

## Tunable Constants

All of these are near the top of the sketch or inside `updateGame()`.

| Constant / value | Where | Meaning |
|------------------|-------|---------|
| `LANE_SPEED[]` | Globals | Traffic speed of each lane |
| `LEVEL_METERS` | Defines | Meters needed per level |
| `FRAME_MS` | Defines | Minimum time between frames |
| `MAX_OBJS` | Defines | Maximum simultaneous road objects |
| `MAX_PARTS` | Defines | Maximum particles |
| `PLAYER_Y` | Defines | Vertical position of the player car |
| `PX_MIN`, `PX_MAX` | Defines | Left and right limits for the car |
| `150.0f`, `18.0f` | `updateGame` | Base speed and per-level speed increase |
| `1.55f` | `updateGame` | Turbo speed multiplier |
| `34.0f` | `updateGame` | Nitro drain per second |
| `11.0f` | `updateGame` | Nitro recharge per second |
| `185.0f`, `215.0f` | `updateGame` | Steering speed normal and turbo |
| `1600.0f` | `updateGame` | Steering acceleration |
| `235.0f`, `13.0f`, `100.0f` | `calcGap` | Spawn gap base, per-level decrease, minimum |
| `tft.begin(40000000)` | `setup` | SPI clock speed |

If the display shows garbage or noise at 40 MHz (some modules or long wires), lower this value to 27000000 or 20000000.

---

## Memory Usage

The road canvas is the largest allocation:

```
180 x 240 pixels x 2 bytes = 86,400 bytes (about 84 KB)
```

It is allocated once in `setup()` using `new GFXcanvas16`. If the allocation fails, the sketch shows "OUT OF MEMORY" on the display and stops. The ESP32-S3 normally has enough internal RAM for this. All other data (objects, particles, variables) is only a few kilobytes.

---

## Serial Debug Output

At 115200 baud the sketch prints messages such as:

```
DEBUG: Car Race booting...
DEBUG: ===== RACE START =====
DEBUG: Level 2
DEBUG: CRASH! lives=2
DEBUG: GAME OVER score=348 best=348
```

If the canvas cannot be allocated, `DEBUG: canvas alloc failed` is printed.

---

## Troubleshooting

| Problem | Likely cause and fix |
|---------|----------------------|
| Display stays white or blank | Check the wiring, make sure the backlight pin is powered, and confirm that the SPI pins match the defines. |
| Garbled picture or noise | Lower the SPI speed in `tft.begin(...)`. Keep wires short. |
| Colors look wrong or inverted | Some ILI9341 clones need a different init sequence or color order. Try another module or library version. |
| "OUT OF MEMORY" on screen | Another part of your project is using too much RAM. Free memory or reduce the canvas size. |
| Buttons do nothing | Confirm each button connects the GPIO to GND (not to 3V3) and that the pin numbers match the defines. |
| A direction is reversed | Swap the `BTN_LEFT` and `BTN_RIGHT` defines. |
| High score is not saved | Make sure the flash partition scheme includes NVS (default schemes do). In some simulators persistence may not be supported. |
| Game feels too hard or too easy | Adjust `LANE_SPEED`, `LEVEL_METERS`, the base speed, and the spawn gap values. |
| Compile error about `writePixels` or `setAddrWindow` | Update the Adafruit GFX and Adafruit ILI9341 libraries to recent versions. |
| Compile error about `tone`, `ledc`, or sound | Not used in this sketch. Make sure you are compiling the correct file. |

---

## Known Limitations

- There is no sound. The sketch does not define a buzzer pin.
- Traffic vehicles never change lanes.
- The high score is a single value with no name entry or leaderboard.
- The frame rate depends on the SPI transfer time of the display. On slower setups the game still runs correctly because of delta-time physics, but it looks less smooth.
- Pressing UP while a game is starting will not trigger turbo until UP has been released once (this is intentional).

---

## Ideas for Extension

- Add a buzzer for engine, crash, and pickup sounds.
- Add vehicles that switch lanes with a warning indicator.
- Add day and night themes, or roadside scenery in the side panels.
- Store the top five scores with initials.
- Add difficulty selection on the title screen.
- Add an analog joystick or accelerometer steering option.
- Add a boost-pad or oil-slick hazard object.

---

## File Overview

| File | Description |
|------|-------------|
| `car_race_turbo.ino` | The complete game sketch |
| `README_ESP32.md` | This document |
| `screenShots/esp32/title_screen.png` | Title screen image |
| `screenShots/esp32/gameplay_nitro.png` | Gameplay image with turbo active |
| `screenShots/esp32/game_over.png` | Game over screen image |
