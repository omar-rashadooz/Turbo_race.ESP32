// =====================================================================
//  CAR RACE - TURBO EDITION   (ESP32-S3 + ILI9341 320x240)
//
//  التحكم:  LEFT / RIGHT = توجيه   |   UP (مسك) = تيربو   |   DOWN = Pause
//  المكتبات: Adafruit GFX Library + Adafruit ILI9341
// =====================================================================
#include <SPI.h>
#include <Adafruit_GFX.h>
#include <Adafruit_ILI9341.h>
#include <Preferences.h>

// ===== التوصيلات (Hardware SPI) =====
#define TFT_CS   10
#define TFT_RST  8
#define TFT_DC   9
#define TFT_MOSI 11
#define TFT_SCK  12
#define TFT_MISO 13

Adafruit_ILI9341 tft = Adafruit_ILI9341(&SPI, TFT_DC, TFT_CS, TFT_RST);

#define BTN_UP    1
#define BTN_DOWN  2
#define BTN_RIGHT 3
#define BTN_LEFT  4

// ===== ألوان =====
#define RGB(r, g, b) ((uint16_t)((((r) & 0xF8) << 8) | (((g) & 0xFC) << 3) | ((b) >> 3)))
const uint16_t C_BLACK    = RGB(0, 0, 0);
const uint16_t C_WHITE    = RGB(255, 255, 255);
const uint16_t C_ROAD     = RGB(44, 44, 50);
const uint16_t C_DASH     = RGB(230, 230, 230);
const uint16_t C_RED      = RGB(220, 30, 30);
const uint16_t C_ORANGE   = RGB(255, 140, 0);
const uint16_t C_YELLOW   = RGB(255, 220, 40);
const uint16_t C_GREEN    = RGB(40, 210, 80);
const uint16_t C_CYAN     = RGB(60, 220, 255);
const uint16_t C_BLUE     = RGB(30, 90, 255);
const uint16_t C_GLASS    = RGB(130, 215, 255);
const uint16_t C_HEAD     = RGB(255, 245, 160);
const uint16_t C_TAIL     = RGB(255, 40, 40);
const uint16_t C_TRAILER  = RGB(205, 205, 212);
const uint16_t C_GOLD     = RGB(255, 205, 30);
const uint16_t C_GOLD_DK  = RGB(190, 130, 10);
const uint16_t C_PANEL    = RGB(14, 16, 28);
const uint16_t C_GRAY     = RGB(140, 150, 170);
const uint16_t C_STREAK   = RGB(120, 120, 145);

const uint16_t CAR_COLORS[] = {
  RGB(220, 40, 40), RGB(240, 200, 30), RGB(200, 60, 200), RGB(240, 120, 20),
  RGB(235, 235, 235), RGB(130, 60, 220), RGB(60, 200, 80)
};
const int NUM_CAR_COLORS = 7;

// ===== أبعاد =====
#define SCREEN_W 320
#define SCREEN_H 240
#define ROAD_X   70      // الطريق في النص، والـ HUD على الجناب
#define ROAD_W   180
#define ROAD_H   240
#define LANES    3
#define LANE_W   60

#define CAR_W    30
#define CAR_H    45
#define TRUCK_W  34
#define TRUCK_H  74
#define PLAYER_Y 178.0f
#define PX_MIN   9.0f
#define PX_MAX   (ROAD_W - CAR_W - 9.0f)

#define MAX_OBJS  8
#define MAX_PARTS 40
#define LEVEL_METERS 120.0f
#define FRAME_MS 20

#define RX (ROAD_X + ROAD_W + 8)   // بداية نصوص الـ HUD اليمين

// سرعة كل حارة (الحارة الشمال أسرع)
const float LANE_SPEED[LANES] = {85.0f, 60.0f, 38.0f};

enum State { S_TITLE, S_PLAY, S_PAUSE, S_OVER };
enum ObjType { T_CAR = 0, T_TRUCK = 1, T_COIN = 2, T_NITRO = 3 };

struct Obj {
  bool active;
  uint8_t type;
  uint8_t lane;
  float x, y;
  int w, h;
  uint16_t color;
};

struct Particle {
  float x, y, vx, vy, life;
  uint16_t color;
};

// ===== زراير مع Debounce =====
struct Button {
  uint8_t pin = 0;
  bool stable = false;
  bool lastRaw = false;
  bool pressedEvt = false;
  unsigned long changedAt = 0;

  void begin(uint8_t p) { pin = p; pinMode(pin, INPUT_PULLUP); }
  void update(unsigned long now) {
    bool raw = (digitalRead(pin) == LOW);
    if (raw != lastRaw) { lastRaw = raw; changedAt = now; }
    if ((now - changedAt) >= 12 && raw != stable) {
      stable = raw;
      if (stable) pressedEvt = true;
    }
  }
  bool down() const { return stable; }
  bool pressed() { bool p = pressedEvt; pressedEvt = false; return p; }
};

Button btnUp, btnDown, btnLeft, btnRight;

// ===== متغيرات اللعبة =====
GFXcanvas16 *canvas = nullptr;   // Frame buffer للطريق (180x240 = ~86KB)
Preferences prefs;

State state = S_TITLE;
Obj objs[MAX_OBJS];
Particle parts[MAX_PARTS];

float px, vx, vCur, scrollY, dist;
float nitro;
bool nitroLocked, turbo, turboArmed;
int lives, level, lastLevel, bonus, passed;
unsigned long best = 0;
bool newBest = false;
float invTimer, shakeTimer, dyingTimer, bannerTimer;
bool dying;
float spawnAccum, spawnGap;
unsigned long lastFrame = 0, overAt = 0;
int titleBlink = -1;

// كاش الـ HUD عشان نرسم اللي اتغير بس
long hudScore = -1, hudBest = -1, hudLevel = -1, hudSpeed = -1, hudLives = -1, hudNitro = -1;

// ===== prototypes =====
void endGame();

// ===== أدوات =====
uint16_t dim(uint16_t c, int pct) {
  int r = (c >> 11) & 31, g = (c >> 5) & 63, b = c & 31;
  r = r * pct / 100; g = g * pct / 100; b = b * pct / 100;
  return (uint16_t)((r << 11) | (g << 5) | b);
}

void printCentered(Adafruit_GFX &g, int width, const char *s, int y, uint8_t size, uint16_t color) {
  g.setTextSize(size);
  g.setTextColor(color);
  int w = (int)strlen(s) * 6 * size;
  g.setCursor((width - w) / 2, y);
  g.print(s);
}

bool overlap(float ax, float ay, float aw, float ah, float bx, float by, float bw, float bh) {
  return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
}

int currentScore() { return (int)(dist / 20.0f) + bonus; }
float laneCenter(int lane) { return LANE_W * lane + LANE_W / 2.0f; }

// =====================================================================
//                              الرسم
// =====================================================================
void drawCarSprite(Adafruit_GFX &g, int x, int y, uint16_t body, bool player) {
  const int w = CAR_W, h = CAR_H;
  // العجل
  g.fillRect(x - 3, y + 6, 4, 11, C_BLACK);
  g.fillRect(x + w - 1, y + 6, 4, 11, C_BLACK);
  g.fillRect(x - 3, y + h - 17, 4, 11, C_BLACK);
  g.fillRect(x + w - 1, y + h - 17, 4, 11, C_BLACK);
  // الجسم + الكابينة
  g.fillRoundRect(x, y, w, h, 6, body);
  g.fillRect(x + 4, y + 10, w - 8, h - 20, dim(body, 70));
  // الازاز (قدام وورا)
  g.fillRect(x + 5, y + 10, w - 10, 9, C_GLASS);
  g.fillRect(x + 5, y + h - 18, w - 10, 7, C_GLASS);
  // النور
  g.fillRect(x + 3, y + 1, 6, 3, C_HEAD);
  g.fillRect(x + w - 9, y + 1, 6, 3, C_HEAD);
  g.fillRect(x + 3, y + h - 4, 6, 3, C_TAIL);
  g.fillRect(x + w - 9, y + h - 4, 6, 3, C_TAIL);
  // خط السباق للاعب
  if (player) {
    g.fillRect(x + w / 2 - 2, y + 2, 4, 8, C_WHITE);
    g.fillRect(x + w / 2 - 2, y + h - 9, 4, 7, C_WHITE);
  }
}

void drawTruckSprite(Adafruit_GFX &g, int x, int y, uint16_t cab) {
  const int w = TRUCK_W, h = TRUCK_H;
  // العجل
  g.fillRect(x - 3, y + 8, 4, 12, C_BLACK);
  g.fillRect(x + w - 1, y + 8, 4, 12, C_BLACK);
  g.fillRect(x - 3, y + h - 34, 4, 12, C_BLACK);
  g.fillRect(x + w - 1, y + h - 34, 4, 12, C_BLACK);
  g.fillRect(x - 3, y + h - 18, 4, 12, C_BLACK);
  g.fillRect(x + w - 1, y + h - 18, 4, 12, C_BLACK);
  // الصندوق
  g.fillRect(x, y + 25, w, h - 25, C_TRAILER);
  g.drawRect(x, y + 25, w, h - 25, dim(C_TRAILER, 60));
  for (int yy = y + 37; yy < y + h - 4; yy += 12) g.drawFastHLine(x + 2, yy, w - 4, dim(C_TRAILER, 75));
  // الكابينة
  g.fillRoundRect(x + 1, y, w - 2, 25, 5, cab);
  g.fillRect(x + 5, y + 4, w - 10, 9, C_GLASS);
  g.fillRect(x + 3, y + 1, 6, 3, C_HEAD);
  g.fillRect(x + w - 9, y + 1, 6, 3, C_HEAD);
  g.fillRect(x + 2, y + h - 4, 6, 3, C_TAIL);
  g.fillRect(x + w - 8, y + h - 4, 6, 3, C_TAIL);
}

void drawCoin(Adafruit_GFX &g, int cx, int cy) {
  float ph = millis() / 170.0f;
  int w = 4 + (int)(12.0f * fabsf(cosf(ph)));   // دوران العملة
  g.fillRoundRect(cx - w / 2, cy - 8, w, 16, w / 2, C_GOLD);
  if (w > 8) g.drawRoundRect(cx - w / 2 + 2, cy - 6, w - 4, 12, (w - 4) / 2, C_GOLD_DK);
}

void drawNitroCan(Adafruit_GFX &g, int cx, int cy) {
  g.fillRoundRect(cx - 8, cy - 11, 16, 22, 4, C_GREEN);
  g.drawRoundRect(cx - 8, cy - 11, 16, 22, 4, C_WHITE);
  g.setTextSize(1);
  g.setTextColor(C_WHITE);
  g.setCursor(cx - 2, cy - 4);
  g.print("N");
}

void pushCanvas() {
  tft.startWrite();
  tft.setAddrWindow(ROAD_X, 0, ROAD_W, ROAD_H);
  tft.writePixels(canvas->getBuffer(), (uint32_t)ROAD_W * ROAD_H);
  tft.endWrite();
}

void renderFrame() {
  GFXcanvas16 &c = *canvas;

  // Screen shake
  int ox = 0, oy = 0;
  if (shakeTimer > 0) {
    int m = (int)(shakeTimer * 14.0f) + 1;
    ox = random(-m, m + 1);
    oy = random(-m, m + 1);
  }

  c.fillScreen(C_ROAD);

  // حواف الطريق (Rumble strips) بتتحرك مع السرعة
  int off = (int)fmodf(scrollY, 32.0f);
  for (int y = -32 + off; y < ROAD_H; y += 32) {
    c.fillRect(ox, y + oy, 5, 16, C_RED);
    c.fillRect(ROAD_W - 5 + ox, y + oy, 5, 16, C_RED);
    c.fillRect(ox, y + 16 + oy, 5, 16, C_WHITE);
    c.fillRect(ROAD_W - 5 + ox, y + 16 + oy, 5, 16, C_WHITE);
  }
  c.drawFastVLine(6 + ox, 0, ROAD_H, dim(C_DASH, 55));
  c.drawFastVLine(ROAD_W - 7 + ox, 0, ROAD_H, dim(C_DASH, 55));

  // خطوط الحارات
  int off2 = (int)fmodf(scrollY, 44.0f);
  for (int y = -44 + off2; y < ROAD_H; y += 44) {
    c.fillRect(58 + ox, y + oy, 4, 22, C_DASH);
    c.fillRect(118 + ox, y + oy, 4, 22, C_DASH);
  }

  // خطوط السرعة وقت التيربو
  if (turbo) {
    for (int i = 0; i < 7; i++) {
      c.drawFastVLine(random(10, ROAD_W - 10), random(0, ROAD_H), random(18, 42), C_STREAK);
    }
  }

  // العربيات والحاجات اللي على الطريق
  for (int i = 0; i < MAX_OBJS; i++) {
    Obj &o = objs[i];
    if (!o.active) continue;
    int x = (int)o.x + ox, y = (int)o.y + oy;
    switch (o.type) {
      case T_CAR:   drawCarSprite(c, x, y, o.color, false); break;
      case T_TRUCK: drawTruckSprite(c, x, y, o.color); break;
      case T_COIN:  drawCoin(c, x + o.w / 2, y + o.h / 2); break;
      case T_NITRO: drawNitroCan(c, x + o.w / 2, y + o.h / 2); break;
    }
  }

  // عربية اللاعب (بتومض وهي محصّنة)
  bool visible = !dying && (invTimer <= 0 || ((int)(invTimer * 12.0f) % 2 == 0));
  if (visible) {
    int x = (int)px + ox, y = (int)PLAYER_Y + oy;
    if (turbo) {  // لهب العادم
      int fl = 10 + random(0, 10);
      c.fillTriangle(x + 6, y + CAR_H - 2, x + CAR_W - 6, y + CAR_H - 2, x + CAR_W / 2, y + CAR_H + fl, C_ORANGE);
      c.fillTriangle(x + 11, y + CAR_H - 2, x + CAR_W - 11, y + CAR_H - 2, x + CAR_W / 2, y + CAR_H + fl / 2, C_YELLOW);
    }
    drawCarSprite(c, x, y, C_BLUE, true);
  }

  // الشرر والانفجارات
  for (int i = 0; i < MAX_PARTS; i++) {
    if (parts[i].life > 0) c.fillRect((int)parts[i].x + ox, (int)parts[i].y + oy, 3, 3, parts[i].color);
  }

  // لافتة المستوى
  if (bannerTimer > 0 && ((int)(bannerTimer * 6.0f) % 2 == 0)) {
    char buf[16];
    snprintf(buf, sizeof(buf), "LEVEL %d", level);
    printCentered(c, ROAD_W, buf, 40, 2, C_GOLD);
  }
}

// =====================================================================
//                               الـ HUD
// =====================================================================
void drawHeart(int x, int y, uint16_t col) {
  tft.fillCircle(x + 3, y + 3, 3, col);
  tft.fillCircle(x + 8, y + 3, 3, col);
  tft.fillTriangle(x, y + 4, x + 11, y + 4, x + 5, y + 11, col);
}

void drawHudStatic() {
  tft.fillRect(0, 0, ROAD_X, SCREEN_H, C_PANEL);
  tft.fillRect(ROAD_X + ROAD_W, 0, SCREEN_W - ROAD_X - ROAD_W, SCREEN_H, C_PANEL);
  tft.drawFastVLine(ROAD_X - 1, 0, SCREEN_H, C_GRAY);
  tft.drawFastVLine(ROAD_X + ROAD_W, 0, SCREEN_H, C_GRAY);
  tft.setTextSize(1);
  tft.setTextColor(C_GRAY);
  tft.setCursor(6, 8);   tft.print("SCORE");
  tft.setCursor(6, 68);  tft.print("BEST");
  tft.setCursor(6, 128); tft.print("LEVEL");
  tft.setCursor(RX, 8);   tft.print("SPEED");
  tft.setCursor(RX, 40);  tft.print("km/h");
  tft.setCursor(RX, 68);  tft.print("LIVES");
  tft.setCursor(RX, 118); tft.print("NITRO");
  tft.drawRect(RX + 10, 130, 24, 100, C_GRAY);
  hudScore = hudBest = hudLevel = hudSpeed = hudLives = hudNitro = -1;
}

void updateHud() {
  long sc = currentScore();
  if (sc > 99999) sc = 99999;
  if (sc != hudScore) {
    hudScore = sc;
    tft.fillRect(4, 20, 64, 18, C_PANEL);
    tft.setTextSize(2); tft.setTextColor(C_WHITE);
    tft.setCursor(6, 22); tft.print(sc);
  }
  long b = (best > 99999) ? 99999 : (long)best;
  if (b != hudBest) {
    hudBest = b;
    tft.fillRect(4, 80, 64, 18, C_PANEL);
    tft.setTextSize(2); tft.setTextColor(C_GOLD);
    tft.setCursor(6, 82); tft.print(b);
  }
  if (level != hudLevel) {
    hudLevel = level;
    tft.fillRect(4, 140, 64, 18, C_PANEL);
    tft.setTextSize(2); tft.setTextColor(C_CYAN);
    tft.setCursor(6, 142); tft.print(level);
  }
  long kmh = (long)(vCur * 0.6f);
  if (kmh != hudSpeed) {
    hudSpeed = kmh;
    tft.fillRect(RX - 2, 20, 62, 18, C_PANEL);
    tft.setTextSize(2); tft.setTextColor(turbo ? C_ORANGE : C_WHITE);
    tft.setCursor(RX, 22); tft.print(kmh);
  }
  if (lives != hudLives) {
    hudLives = lives;
    tft.fillRect(RX - 2, 82, 62, 14, C_PANEL);
    for (int i = 0; i < 3; i++) drawHeart(RX + i * 18, 82, i < lives ? C_RED : dim(C_GRAY, 35));
  }
  long key = (long)nitro * 4 + (nitroLocked ? 2 : 0) + (turbo ? 1 : 0);
  if (key != hudNitro) {
    hudNitro = key;
    int bx = RX + 10, by = 130, bw = 24, bh = 100, inner = bh - 2;
    int fill = (int)(nitro * inner / 100.0f);
    tft.fillRect(bx + 1, by + 1, bw - 2, inner, C_BLACK);
    uint16_t col = nitroLocked ? C_RED : (nitro < 30 ? C_ORANGE : (turbo ? C_CYAN : C_GREEN));
    if (fill > 0) tft.fillRect(bx + 1, by + 1 + inner - fill, bw - 2, fill, col);
  }
}

// =====================================================================
//                       الشاشات (Title / Pause / Over)
// =====================================================================
void drawTitle() {
  tft.fillScreen(C_BLACK);
  printCentered(tft, SCREEN_W, "CAR RACE", 27, 4, C_RED);
  printCentered(tft, SCREEN_W, "CAR RACE", 24, 4, C_CYAN);
  printCentered(tft, SCREEN_W, "TURBO EDITION", 66, 2, C_GOLD);
  drawCarSprite(tft, 145, 98, C_BLUE, true);
  printCentered(tft, SCREEN_W, "LEFT / RIGHT : Steer", 152, 1, C_GRAY);
  printCentered(tft, SCREEN_W, "UP (hold) : Turbo", 166, 1, C_GRAY);
  printCentered(tft, SCREEN_W, "DOWN : Pause", 180, 1, C_GRAY);
  char buf[24];
  snprintf(buf, sizeof(buf), "BEST: %lu", best);
  printCentered(tft, SCREEN_W, buf, 194, 2, C_GOLD);
  titleBlink = -1;
}

void drawPause() {
  int x = ROAD_X + 15, y = 90;
  tft.fillRoundRect(x, y, 150, 60, 8, C_BLACK);
  tft.drawRoundRect(x, y, 150, 60, 8, C_WHITE);
  printCentered(tft, SCREEN_W, "PAUSED", y + 10, 2, C_WHITE);
  printCentered(tft, SCREEN_W, "DOWN = resume", y + 38, 1, C_GRAY);
}

void drawGameOver() {
  tft.fillScreen(RGB(70, 0, 0));
  printCentered(tft, SCREEN_W, "CRASHED!", 30, 4, C_WHITE);
  char buf[40];
  snprintf(buf, sizeof(buf), "Score: %d", currentScore());
  printCentered(tft, SCREEN_W, buf, 88, 3, C_YELLOW);
  snprintf(buf, sizeof(buf), "Best: %lu", best);
  printCentered(tft, SCREEN_W, buf, 126, 2, C_WHITE);
  if (newBest) printCentered(tft, SCREEN_W, "NEW BEST!", 150, 2, C_GOLD);
  snprintf(buf, sizeof(buf), "Distance %dm   Cars passed %d", (int)(dist / 20.0f), passed);
  printCentered(tft, SCREEN_W, buf, 180, 1, C_GRAY);
  printCentered(tft, SCREEN_W, "UP to play again", 205, 2, C_WHITE);
}

// =====================================================================
//                          منطق اللعبة
// =====================================================================
void burst(float x, float y, int n, uint16_t c1, uint16_t c2) {
  for (int i = 0; i < n; i++) {
    for (int k = 0; k < MAX_PARTS; k++) {
      if (parts[k].life <= 0) {
        parts[k].x = x; parts[k].y = y;
        parts[k].vx = random(-140, 141);
        parts[k].vy = random(-160, 81);
        parts[k].life = 0.35f + random(0, 40) / 100.0f;
        parts[k].color = (i & 1) ? c1 : c2;
        break;
      }
    }
  }
}

void updateParticles(float dt) {
  for (int i = 0; i < MAX_PARTS; i++) {
    if (parts[i].life <= 0) continue;
    parts[i].life -= dt;
    parts[i].x += parts[i].vx * dt;
    parts[i].y += (parts[i].vy + vCur * 0.7f) * dt;
  }
}

bool laneBusy(int lane, float limitY, bool obstaclesOnly) {
  for (int i = 0; i < MAX_OBJS; i++) {
    if (objs[i].active && objs[i].lane == lane && objs[i].y < limitY) {
      if (!obstaclesOnly || objs[i].type <= T_TRUCK) return true;
    }
  }
  return false;
}

bool trySpawn() {
  int slot = -1;
  for (int i = 0; i < MAX_OBJS; i++) if (!objs[i].active) { slot = i; break; }
  if (slot < 0) return false;

  int roll = random(100);
  uint8_t type;
  if (roll < 10)                       type = (nitro < 75.0f) ? T_NITRO : T_COIN;
  else if (roll < 22)                  type = T_COIN;
  else if (level >= 2 && roll < 45)    type = T_TRUCK;
  else                                 type = T_CAR;

  int start = random(LANES);
  for (int k = 0; k < LANES; k++) {
    int lane = (start + k) % LANES;
    if (laneBusy(lane, 70.0f, false)) continue;      // لازم مسافة بين العربيات في نفس الحارة
    if (type <= T_TRUCK) {                           // لازم تفضل حارة فاضية على الأقل
      int freeLanes = 0;
      for (int l = 0; l < LANES; l++) if (l != lane && !laneBusy(l, 180.0f, true)) freeLanes++;
      if (freeLanes == 0) continue;
    }
    Obj &o = objs[slot];
    o.active = true;
    o.type = type;
    o.lane = lane;
    switch (type) {
      case T_CAR:   o.w = CAR_W;   o.h = CAR_H;   break;
      case T_TRUCK: o.w = TRUCK_W; o.h = TRUCK_H; break;
      case T_COIN:  o.w = 16;      o.h = 16;      break;
      default:      o.w = 16;      o.h = 22;      break;
    }
    o.x = laneCenter(lane) - o.w / 2.0f;
    o.y = -o.h;
    o.color = CAR_COLORS[random(0, NUM_CAR_COLORS)];
    return true;
  }
  return false;
}

float calcGap() {
  float g = 235.0f - level * 13.0f;
  if (g < 100.0f) g = 100.0f;
  return g + random(0, 70);
}

void crash(Obj &o) {
  lives--;
  float cx = px + CAR_W / 2.0f, cy = PLAYER_Y + 8;
  burst(cx, cy, 22, C_ORANGE, C_YELLOW);
  burst(cx, cy, 10, C_WHITE, C_RED);
  shakeTimer = 0.4f;
  invTimer = 2.0f;
  vCur = fmaxf(110.0f, vCur * 0.55f);
  o.active = false;
  Serial.printf("DEBUG: CRASH! lives=%d\n", lives);
  if (lives <= 0) {
    dying = true;
    dyingTimer = 0.9f;
    invTimer = 0;
  }
}

void updateGame(float dt) {
  // ----- المستوى والسرعة الأساسية -----
  level = 1 + (int)((dist / 20.0f) / LEVEL_METERS);
  if (level != lastLevel) {
    lastLevel = level;
    bannerTimer = 1.4f;
    Serial.printf("DEBUG: Level %d\n", level);
  }
  int lv = level - 1;
  if (lv > 10) lv = 10;
  float base = 150.0f + lv * 18.0f;

  // ----- التيربو -----
  if (!btnUp.down()) turboArmed = true;
  bool wantTurbo = btnUp.down() && turboArmed && !dying;
  if (nitroLocked && nitro >= 25.0f) nitroLocked = false;
  turbo = wantTurbo && !nitroLocked && nitro > 0;
  if (turbo) {
    nitro -= 34.0f * dt;
    if (nitro <= 0) { nitro = 0; nitroLocked = true; turbo = false; }
  } else {
    nitro += 11.0f * dt;
    if (nitro > 100.0f) nitro = 100.0f;
  }

  // ----- السرعة (تسارع تدريجي) -----
  float vTarget = dying ? 0.0f : base * (turbo ? 1.55f : 1.0f);
  float rate = (vTarget > vCur) ? 170.0f : 300.0f;
  if (vCur < vTarget) vCur = fminf(vTarget, vCur + rate * dt);
  else                vCur = fmaxf(vTarget, vCur - rate * dt);

  // ----- التوجيه (بعجلة وانسيابية) -----
  int dir = 0;
  if (!dying) {
    if (btnLeft.down())  dir -= 1;
    if (btnRight.down()) dir += 1;
  }
  float vxT = dir * (turbo ? 215.0f : 185.0f);
  float a = 1600.0f * dt;
  if (vx < vxT) vx = fminf(vxT, vx + a); else vx = fmaxf(vxT, vx - a);
  px += vx * dt;
  if (px < PX_MIN) { px = PX_MIN; vx = 0; }
  if (px > PX_MAX) { px = PX_MAX; vx = 0; }

  // ----- حركة الطريق -----
  float scroll = vCur * dt;
  dist += scroll;
  scrollY += scroll;
  if (scrollY > 1408.0f) scrollY -= 1408.0f;   // 1408 = ضعف مضاعف 32 و 44

  // ----- ظهور عربيات جديدة -----
  if (!dying) {
    spawnAccum += scroll;
    if (spawnAccum >= spawnGap) {
      if (trySpawn()) { spawnAccum = 0; spawnGap = calcGap(); }
      else            { spawnAccum = spawnGap - 30.0f; }   // جرّب تاني بعد شوية
    }
  }

  // ----- تحديث الأجسام والتصادم -----
  for (int i = 0; i < MAX_OBJS; i++) {
    Obj &o = objs[i];
    if (!o.active) continue;
    o.y += (vCur - LANE_SPEED[o.lane]) * dt;

    if (o.y > ROAD_H) {                       // عدّت من غير خبطة
      if (o.type <= T_TRUCK) {
        passed++;
        bonus += 10;
      }
      o.active = false;
      continue;
    }
    if (o.y < -o.h - 120) { o.active = false; continue; }
    if (dying) continue;

    if (o.type <= T_TRUCK) {
      if (invTimer <= 0 &&
          overlap(px + 3, PLAYER_Y + 4, CAR_W - 6, CAR_H - 8, o.x + 2, o.y + 2, o.w - 4, o.h - 4)) {
        crash(o);
      }
    } else if (overlap(px + 2, PLAYER_Y + 2, CAR_W - 4, CAR_H - 4, o.x, o.y, o.w, o.h)) {
      if (o.type == T_COIN) {
        bonus += 25;
        burst(o.x + 8, o.y + 8, 8, C_GOLD, C_WHITE);
      } else {
        nitro += 35.0f;
        if (nitro > 100.0f) nitro = 100.0f;
        burst(o.x + 8, o.y + 11, 8, C_GREEN, C_WHITE);
      }
      o.active = false;
    }
  }

  // ----- المؤقتات -----
  if (invTimer > 0)    invTimer -= dt;
  if (shakeTimer > 0)  shakeTimer -= dt;
  if (bannerTimer > 0) bannerTimer -= dt;
  updateParticles(dt);

  if (dying) {
    dyingTimer -= dt;
    if (dyingTimer <= 0) endGame();
  }
}

void startGame() {
  px = (ROAD_W - CAR_W) / 2.0f;
  vx = 0; vCur = 0; scrollY = 0; dist = 0;
  bonus = 0; passed = 0; lives = 3;
  nitro = 100; nitroLocked = false; turbo = false; turboArmed = false;
  invTimer = shakeTimer = dyingTimer = bannerTimer = 0;
  dying = false;
  level = 1; lastLevel = 1;
  spawnAccum = -160.0f; spawnGap = 210.0f;
  for (int i = 0; i < MAX_OBJS; i++) objs[i].active = false;
  for (int i = 0; i < MAX_PARTS; i++) parts[i].life = 0;

  btnUp.pressed(); btnDown.pressed();   // امسح أي ضغطة قديمة

  drawHudStatic();
  updateHud();
  renderFrame();
  pushCanvas();

  lastFrame = millis();
  state = S_PLAY;
  Serial.println("DEBUG: ===== RACE START =====");
}

void endGame() {
  int sc = currentScore();
  newBest = false;
  if ((unsigned long)sc > best) {
    best = sc;
    newBest = true;
    prefs.putULong("best", best);
  }
  Serial.printf("DEBUG: GAME OVER score=%d best=%lu\n", sc, best);
  state = S_OVER;
  overAt = millis();
  drawGameOver();   // بترسم مرة واحدة بس
}

// =====================================================================
//                           Arduino
// =====================================================================
void setup() {
  Serial.begin(115200);
  delay(300);
  Serial.println("DEBUG: Car Race booting...");

  btnUp.begin(BTN_UP);
  btnDown.begin(BTN_DOWN);
  btnLeft.begin(BTN_LEFT);
  btnRight.begin(BTN_RIGHT);

  SPI.begin(TFT_SCK, TFT_MISO, TFT_MOSI, TFT_CS);
  tft.begin(40000000);
  tft.setRotation(1);
  randomSeed(esp_random());

  prefs.begin("carrace", false);
  best = prefs.getULong("best", 0);

  canvas = new GFXcanvas16(ROAD_W, ROAD_H);
  if (!canvas || !canvas->getBuffer()) {
    tft.fillScreen(C_RED);
    printCentered(tft, SCREEN_W, "OUT OF MEMORY", 110, 2, C_WHITE);
    Serial.println("DEBUG: canvas alloc failed");
    while (true) delay(1000);
  }

  state = S_TITLE;
  drawTitle();
}

void loop() {
  unsigned long now = millis();
  btnUp.update(now);
  btnDown.update(now);
  btnLeft.update(now);
  btnRight.update(now);

  switch (state) {
    case S_TITLE: {
      int on = (now / 500) % 2;
      if (on != titleBlink) {
        titleBlink = on;
        tft.fillRect(40, 214, 240, 20, C_BLACK);
        if (on) printCentered(tft, SCREEN_W, "PRESS UP TO START", 216, 2, C_WHITE);
      }
      if (btnUp.pressed()) startGame();
      break;
    }

    case S_PLAY:
      if (btnDown.pressed()) {
        state = S_PAUSE;
        drawPause();
        break;
      }
      if (now - lastFrame >= FRAME_MS) {
        float dt = (now - lastFrame) / 1000.0f;
        if (dt > 0.05f) dt = 0.05f;
        lastFrame = now;
        updateGame(dt);
        if (state == S_PLAY) {
          renderFrame();
          pushCanvas();
          updateHud();
        }
      }
      break;

    case S_PAUSE:
      if (btnDown.pressed()) {
        state = S_PLAY;
        lastFrame = millis();
      }
      break;

    case S_OVER: {
      bool p = btnUp.pressed();
      if (p && (now - overAt) > 700) startGame();   // نص ثانية انتظار عشان الضغطة القديمة
      break;
    }
  }
}
