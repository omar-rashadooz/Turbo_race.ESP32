package com.rashadooz.carrace;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.Random;

/**
 * منطق اللعبة بالكامل (بدون أي رسم).
 * منقول من نسخة ESP32 بنفس الأبعاد والأرقام: شاشة منطقية 320x240 والطريق 180x240.
 */
public class Game {

    // ===== أبعاد منطقية (نفس شاشة ILI9341) =====
    public static final int SCREEN_W = 320;
    public static final int SCREEN_H = 240;
    public static final int ROAD_X = 70;
    public static final int ROAD_W = 180;
    public static final int ROAD_H = 240;
    public static final int LANES = 3;
    public static final int LANE_W = 60;

    public static final int CAR_W = 30;
    public static final int CAR_H = 45;
    public static final int TRUCK_W = 34;
    public static final int TRUCK_H = 74;
    public static final float PLAYER_Y = 178f;
    public static final float PX_MIN = 9f;
    public static final float PX_MAX = ROAD_W - CAR_W - 9f;

    public static final int MAX_OBJS = 8;
    public static final int MAX_PARTS = 40;
    public static final float LEVEL_METERS = 120f;

    // سرعة كل حارة (الشمال أسرع)
    static final float[] LANE_SPEED = {85f, 60f, 38f};

    public static final int T_CAR = 0;
    public static final int T_TRUCK = 1;
    public static final int T_COIN = 2;
    public static final int T_NITRO = 3;

    public enum State { TITLE, PLAY, PAUSE, OVER }

    public static final class Obj {
        boolean active;
        int type;
        int lane;
        float x, y;
        int w, h;
        int color;
    }

    public static final class Particle {
        float x, y, vx, vy, life;
        int color;
    }

    static final int[] CAR_COLORS = {
            Color.rgb(220, 40, 40), Color.rgb(240, 200, 30), Color.rgb(200, 60, 200),
            Color.rgb(240, 120, 20), Color.rgb(235, 235, 235), Color.rgb(130, 60, 220),
            Color.rgb(60, 200, 80)
    };

    private static final int COL_GOLD = Color.rgb(255, 205, 30);
    private static final int COL_WHITE = Color.WHITE;
    private static final int COL_ORANGE = Color.rgb(255, 140, 0);
    private static final int COL_YELLOW = Color.rgb(255, 220, 40);
    private static final int COL_GREEN = Color.rgb(40, 210, 80);
    private static final int COL_RED = Color.rgb(220, 30, 30);

    // ===== مدخلات التحكم (بتتحدث من الـ UI thread) =====
    public volatile boolean inLeft, inRight, inTurbo;

    // ===== حالة اللعبة (package-private عشان الـ Renderer يقراها) =====
    State state = State.TITLE;
    final Obj[] objs = new Obj[MAX_OBJS];
    final Particle[] parts = new Particle[MAX_PARTS];

    float px, vx, vCur, scrollY, dist, nitro;
    boolean nitroLocked, turbo, turboArmed, dying, newBest;
    int lives, level, lastLevel, bonus, passed, best;
    float invTimer, shakeTimer, dyingTimer, bannerTimer, spawnAccum, spawnGap;
    long overAtMs;
    private boolean hapticPending;

    private final Random rnd = new Random();
    private final SharedPreferences prefs;
    final Sfx sfx = new Sfx();

    public Game(Context ctx) {
        prefs = ctx.getSharedPreferences("carrace", Context.MODE_PRIVATE);
        best = prefs.getInt("best", 0);
        sfx.enabled = prefs.getBoolean("sound", true);
        for (int i = 0; i < MAX_OBJS; i++) objs[i] = new Obj();
        for (int i = 0; i < MAX_PARTS; i++) parts[i] = new Particle();
    }

    // =====================================================================
    //                         أوامر من الـ UI
    // =====================================================================
    public synchronized State getState() {
        return state;
    }

    public synchronized float getNitro() {
        return nitro;
    }

    public synchronized boolean isNitroLocked() {
        return nitroLocked;
    }

    public synchronized boolean isSoundOn() {
        return sfx.enabled;
    }

    public synchronized boolean consumeHaptic() {
        boolean h = hapticPending;
        hapticPending = false;
        return h;
    }

    public synchronized void tapStart() {
        if (state == State.TITLE) {
            startGame();
        } else if (state == State.OVER && System.currentTimeMillis() - overAtMs > 700) {
            startGame();
        }
    }

    public synchronized void togglePause() {
        if (state == State.PLAY) state = State.PAUSE;
        else if (state == State.PAUSE) state = State.PLAY;
    }

    public synchronized void pauseIfPlaying() {
        if (state == State.PLAY) state = State.PAUSE;
    }

    public synchronized void toggleSound() {
        sfx.enabled = !sfx.enabled;
        prefs.edit().putBoolean("sound", sfx.enabled).apply();
    }

    /** زرار الرجوع: بيرجع true لو اتعامل معاه جوه اللعبة. */
    public synchronized boolean goBack() {
        if (state == State.PLAY) {
            state = State.PAUSE;
            return true;
        }
        if (state == State.PAUSE) {
            state = State.PLAY;
            return true;
        }
        if (state == State.OVER) {
            state = State.TITLE;
            return true;
        }
        return false;
    }

    public void release() {
        sfx.release();
    }

    // =====================================================================
    //                              منطق
    // =====================================================================
    private static boolean overlap(float ax, float ay, float aw, float ah,
                                   float bx, float by, float bw, float bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }

    int currentScore() {
        return (int) (dist / 20f) + bonus;
    }

    private static float laneCenter(int lane) {
        return LANE_W * lane + LANE_W / 2f;
    }

    private void burst(float x, float y, int n, int c1, int c2) {
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < MAX_PARTS; k++) {
                Particle p = parts[k];
                if (p.life <= 0) {
                    p.x = x;
                    p.y = y;
                    p.vx = rnd.nextInt(281) - 140;
                    p.vy = rnd.nextInt(241) - 160;
                    p.life = 0.35f + rnd.nextInt(40) / 100f;
                    p.color = (i & 1) == 1 ? c1 : c2;
                    break;
                }
            }
        }
    }

    private void updateParticles(float dt) {
        for (int i = 0; i < MAX_PARTS; i++) {
            Particle p = parts[i];
            if (p.life <= 0) continue;
            p.life -= dt;
            p.x += p.vx * dt;
            p.y += (p.vy + vCur * 0.7f) * dt;
        }
    }

    private boolean laneBusy(int lane, float limitY, boolean obstaclesOnly) {
        for (int i = 0; i < MAX_OBJS; i++) {
            Obj o = objs[i];
            if (o.active && o.lane == lane && o.y < limitY) {
                if (!obstaclesOnly || o.type <= T_TRUCK) return true;
            }
        }
        return false;
    }

    private boolean trySpawn() {
        int slot = -1;
        for (int i = 0; i < MAX_OBJS; i++) {
            if (!objs[i].active) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return false;

        int roll = rnd.nextInt(100);
        int type;
        if (roll < 10) type = (nitro < 75f) ? T_NITRO : T_COIN;
        else if (roll < 22) type = T_COIN;
        else if (level >= 2 && roll < 45) type = T_TRUCK;
        else type = T_CAR;

        int start = rnd.nextInt(LANES);
        for (int k = 0; k < LANES; k++) {
            int lane = (start + k) % LANES;
            if (laneBusy(lane, 70f, false)) continue;     // مسافة بين العربيات في نفس الحارة
            if (type <= T_TRUCK) {                        // لازم تفضل حارة فاضية على الأقل
                int freeLanes = 0;
                for (int l = 0; l < LANES; l++) {
                    if (l != lane && !laneBusy(l, 180f, true)) freeLanes++;
                }
                if (freeLanes == 0) continue;
            }
            Obj o = objs[slot];
            o.active = true;
            o.type = type;
            o.lane = lane;
            switch (type) {
                case T_CAR:
                    o.w = CAR_W;
                    o.h = CAR_H;
                    break;
                case T_TRUCK:
                    o.w = TRUCK_W;
                    o.h = TRUCK_H;
                    break;
                case T_COIN:
                    o.w = 16;
                    o.h = 16;
                    break;
                default:
                    o.w = 16;
                    o.h = 22;
                    break;
            }
            o.x = laneCenter(lane) - o.w / 2f;
            o.y = -o.h;
            o.color = CAR_COLORS[rnd.nextInt(CAR_COLORS.length)];
            return true;
        }
        return false;
    }

    private float calcGap() {
        float g = 235f - level * 13f;
        if (g < 100f) g = 100f;
        return g + rnd.nextInt(70);
    }

    private void crash(Obj o) {
        lives--;
        float cx = px + CAR_W / 2f;
        float cy = PLAYER_Y + 8;
        burst(cx, cy, 22, COL_ORANGE, COL_YELLOW);
        burst(cx, cy, 10, COL_WHITE, COL_RED);
        shakeTimer = 0.4f;
        invTimer = 2.0f;
        vCur = Math.max(110f, vCur * 0.55f);
        o.active = false;
        hapticPending = true;
        sfx.crash();
        if (lives <= 0) {
            dying = true;
            dyingTimer = 0.9f;
            invTimer = 0;
        }
    }

    public synchronized void startGame() {
        px = (ROAD_W - CAR_W) / 2f;
        vx = 0;
        vCur = 0;
        scrollY = 0;
        dist = 0;
        bonus = 0;
        passed = 0;
        lives = 3;
        nitro = 100f;
        nitroLocked = false;
        turbo = false;
        turboArmed = false;
        invTimer = 0;
        shakeTimer = 0;
        dyingTimer = 0;
        bannerTimer = 0;
        dying = false;
        newBest = false;
        level = 1;
        lastLevel = 1;
        spawnAccum = -160f;
        spawnGap = 210f;
        for (int i = 0; i < MAX_OBJS; i++) objs[i].active = false;
        for (int i = 0; i < MAX_PARTS; i++) parts[i].life = 0;
        state = State.PLAY;
    }

    private void endGame() {
        int sc = currentScore();
        newBest = false;
        if (sc > best) {
            best = sc;
            newBest = true;
            prefs.edit().putInt("best", best).apply();
        }
        state = State.OVER;
        overAtMs = System.currentTimeMillis();
    }

    public synchronized void update(float dt) {
        if (state != State.PLAY) return;

        // ----- المستوى والسرعة الأساسية -----
        level = 1 + (int) ((dist / 20f) / LEVEL_METERS);
        if (level != lastLevel) {
            lastLevel = level;
            bannerTimer = 1.4f;
            sfx.levelUp();
        }
        int lv = Math.min(level - 1, 10);
        float base = 150f + lv * 18f;

        // ----- التيربو -----
        if (!inTurbo) turboArmed = true;
        boolean wantTurbo = inTurbo && turboArmed && !dying;
        if (nitroLocked && nitro >= 25f) nitroLocked = false;
        turbo = wantTurbo && !nitroLocked && nitro > 0;
        if (turbo) {
            nitro -= 34f * dt;
            if (nitro <= 0) {
                nitro = 0;
                nitroLocked = true;
                turbo = false;
            }
        } else {
            nitro += 11f * dt;
            if (nitro > 100f) nitro = 100f;
        }

        // ----- السرعة -----
        float vTarget = dying ? 0f : base * (turbo ? 1.55f : 1f);
        float rate = (vTarget > vCur) ? 170f : 300f;
        if (vCur < vTarget) vCur = Math.min(vTarget, vCur + rate * dt);
        else vCur = Math.max(vTarget, vCur - rate * dt);

        // ----- التوجيه -----
        int dir = 0;
        if (!dying) {
            if (inLeft) dir -= 1;
            if (inRight) dir += 1;
        }
        float vxT = dir * (turbo ? 215f : 185f);
        float a = 1600f * dt;
        if (vx < vxT) vx = Math.min(vxT, vx + a);
        else vx = Math.max(vxT, vx - a);
        px += vx * dt;
        if (px < PX_MIN) {
            px = PX_MIN;
            vx = 0;
        }
        if (px > PX_MAX) {
            px = PX_MAX;
            vx = 0;
        }

        // ----- حركة الطريق -----
        float scroll = vCur * dt;
        dist += scroll;
        scrollY += scroll;
        if (scrollY > 1408f) scrollY -= 1408f;   // 1408 = مضاعف مشترك لـ 32 و 44

        // ----- ظهور عربيات جديدة -----
        if (!dying) {
            spawnAccum += scroll;
            if (spawnAccum >= spawnGap) {
                if (trySpawn()) {
                    spawnAccum = 0;
                    spawnGap = calcGap();
                } else {
                    spawnAccum = spawnGap - 30f;   // جرّب تاني بعد شوية
                }
            }
        }

        // ----- الأجسام والتصادم -----
        for (int i = 0; i < MAX_OBJS; i++) {
            Obj o = objs[i];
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
            if (o.y < -o.h - 120) {
                o.active = false;
                continue;
            }
            if (dying) continue;

            if (o.type <= T_TRUCK) {
                if (invTimer <= 0 && overlap(px + 3, PLAYER_Y + 4, CAR_W - 6, CAR_H - 8,
                        o.x + 2, o.y + 2, o.w - 4, o.h - 4)) {
                    crash(o);
                }
            } else if (overlap(px + 2, PLAYER_Y + 2, CAR_W - 4, CAR_H - 4, o.x, o.y, o.w, o.h)) {
                if (o.type == T_COIN) {
                    bonus += 25;
                    burst(o.x + 8, o.y + 8, 8, COL_GOLD, COL_WHITE);
                    sfx.coin();
                } else {
                    nitro = Math.min(100f, nitro + 35f);
                    burst(o.x + 8, o.y + 11, 8, COL_GREEN, COL_WHITE);
                    sfx.nitro();
                }
                o.active = false;
            }
        }

        // ----- المؤقتات -----
        if (invTimer > 0) invTimer -= dt;
        if (shakeTimer > 0) shakeTimer -= dt;
        if (bannerTimer > 0) bannerTimer -= dt;
        updateParticles(dt);

        if (dying) {
            dyingTimer -= dt;
            if (dyingTimer <= 0) endGame();
        }
    }
}
