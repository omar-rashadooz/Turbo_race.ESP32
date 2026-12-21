package com.rashadooz.carrace;

import android.content.Context;

import java.util.Random;

/**
 * منطق اللعبة كله (بدون رسم).
 *
 * العالم: x = عرض الطريق (0..264 = 6 حارات x 44)، z = المسافة قدام العربية (0 = اللاعب، 720 = الأفق).
 * الـ Renderer بيحوّل (x, z) لمنظور 3D على الشاشة.
 */
public class Game {

    public static final int LANES = 6;
    public static final float LANE_W = 44f;
    public static final float ROAD_W = LANES * LANE_W;
    public static final float PLAYER_W = 34f;
    public static final float PLAYER_L = 40f;
    public static final float PX_MIN = 20f;
    public static final float PX_MAX = ROAD_W - 20f;
    public static final float Z_SPAWN = 720f;
    public static final int MAX_OBJS = 18;
    public static final int MAX_PARTS = 56;
    public static final float LEVEL_METERS = 120f;
    public static final int COIN_VALUE = 5;

    // سرعة كل حارة (الشمال أسرع)
    static final float[] LANE_SPEED = {120f, 105f, 90f, 75f, 60f, 45f};

    public static final int T_CAR = 0;
    public static final int T_TRUCK = 1;
    public static final int T_COIN = 2;
    public static final int T_NITRO = 3;

    public enum State { MENU, GARAGE, SETTINGS, PLAY, PAUSE, OVER }

    public static final class Obj {
        boolean active, near;
        int type, lane, color, style;
        float x, z, w, l;
        float spin;
    }

    public static final class Particle {
        float x, z, h, vx, vz, vh, life, maxLife, size;
        int color;
    }

    // ===== الحالة =====
    State state = State.MENU;
    final Obj[] objs = new Obj[MAX_OBJS];
    final Particle[] parts = new Particle[MAX_PARTS];
    final Profile profile;
    final Sfx sfx;
    Cars.Stats st;
    Random rnd = new Random();

    // مدخلات (من الـ UI thread)
    public volatile boolean inLeft, inRight, inTurbo;

    float px, vx, vCur, scrollZ, dist, nitro, menuT;
    boolean nitroLocked, turbo, turboArmed, dying, newBest, prevTurbo;
    int lives, maxLives, level, lastLevel, bonus, passed, runCoins, nearCount, overReward;
    float invTimer, shakeTimer, dyingTimer, bannerTimer, nearTimer, spawnAccum, spawnGap;
    String bannerText = "";
    int gCar;                         // السيارة المعروضة في الجراج
    String toast = "";
    float toastTimer;
    boolean resetArmed;
    float resetTimer;
    long overAtMs;
    private boolean hapticPending;

    public Game(Context ctx) {
        profile = new Profile(ctx);
        sfx = new Sfx();
        for (int i = 0; i < MAX_OBJS; i++) objs[i] = new Obj();
        for (int i = 0; i < MAX_PARTS; i++) parts[i] = new Particle();
        gCar = profile.selected;
        applySettings();
    }

    private void applySettings() {
        sfx.setEnabled(profile.sound);
        sfx.setEngineEnabled(profile.engine);
        sfx.setVolume(profile.volumeF());
    }

    // =====================================================================
    //                            أوامر من الـ UI
    // =====================================================================
    public synchronized State getState() { return state; }
    public synchronized float getNitro() { return nitro; }
    public synchronized boolean isNitroLocked() { return nitroLocked; }

    public synchronized boolean consumeHaptic() {
        boolean h = hapticPending && profile.vibration;
        hapticPending = false;
        return h;
    }

    public synchronized void setState(State s) {
        state = s;
        if (s == State.GARAGE) gCar = profile.selected;
    }

    public synchronized void persist() { profile.save(); }

    public synchronized void togglePause() {
        if (state == State.PLAY) state = State.PAUSE;
        else if (state == State.PAUSE) state = State.PLAY;
    }

    public synchronized void pauseIfPlaying() {
        if (state == State.PLAY) state = State.PAUSE;
    }

    /** خروج من الجولة للقائمة (بيحسب المكافأة برضه). */
    public synchronized void quitToMenu() {
        if (state == State.PLAY || state == State.PAUSE) finishRun();
        state = State.MENU;
    }

    /** زرار الرجوع: بيرجع true لو اتعامل معاه جوه اللعبة. */
    public synchronized boolean goBack() {
        switch (state) {
            case PLAY:
                state = State.PAUSE;
                return true;
            case PAUSE:
                state = State.PLAY;
                return true;
            case OVER:
            case GARAGE:
            case SETTINGS:
                state = State.MENU;
                sfx.back();
                return true;
            default:
                return false;
        }
    }

    public void release() { sfx.release(); }

    // ---- الجراج ----
    private void showToast(String s) {
        toast = s;
        toastTimer = 2.2f;
    }

    public synchronized void garagePrev() {
        gCar = (gCar + Cars.COUNT - 1) % Cars.COUNT;
        sfx.click();
    }

    public synchronized void garageNext() {
        gCar = (gCar + 1) % Cars.COUNT;
        sfx.click();
    }

    public synchronized void garageAction() {
        if (!profile.owned[gCar]) {
            int price = Cars.price(gCar);
            if (profile.buyCar(gCar)) {
                sfx.buy();
                showToast(Cars.MODELS[gCar].name + " purchased!");
            } else {
                sfx.deny();
                showToast("Need " + (price - profile.coins) + " more coins");
            }
        } else if (profile.selected != gCar) {
            profile.select(gCar);
            sfx.click();
            showToast(Cars.MODELS[gCar].name + " selected");
        }
    }

    public synchronized void garageUpgrade(int part) {
        if (!profile.owned[gCar]) {
            sfx.deny();
            showToast("Buy this car first");
            return;
        }
        int lvl = profile.lv[gCar][part];
        if (lvl >= Cars.MAX_LVL) {
            sfx.deny();
            showToast(Cars.PART_NAMES[part] + " is maxed out");
            return;
        }
        int cost = Cars.upgradeCost(gCar, part, lvl);
        if (profile.upgrade(gCar, part)) {
            sfx.upgrade();
            showToast(Cars.PART_NAMES[part] + " upgraded to level " + (lvl + 1));
        } else {
            sfx.deny();
            showToast("Need " + (cost - profile.coins) + " more coins");
        }
    }

    // ---- الإعدادات ----
    public synchronized void settingsTap(int row) {
        switch (row) {
            case 0:
                profile.sound = !profile.sound;
                break;
            case 1:
                profile.engine = !profile.engine;
                break;
            case 2:
                profile.volume = (profile.volume + 1) % 4;
                break;
            case 3:
                profile.vibration = !profile.vibration;
                break;
            case 4:
                profile.quality = 1 - profile.quality;
                break;
            case 5:
                if (!resetArmed) {
                    resetArmed = true;
                    resetTimer = 3f;
                    sfx.deny();
                    showToast("Tap again to erase all progress");
                    return;
                }
                profile.resetProgress();
                resetArmed = false;
                gCar = 0;
                sfx.crash();
                showToast("Progress erased");
                return;
            default:
                return;
        }
        applySettings();
        profile.save();
        sfx.click();
    }

    // =====================================================================
    //                               منطق
    // =====================================================================
    int currentScore() { return (int) (dist / 20f) + bonus; }

    static float laneCenter(int lane) { return LANE_W * lane + LANE_W / 2f; }

    private void burst(float x, float z, float h, int n, int c1, int c2) {
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < MAX_PARTS; k++) {
                Particle p = parts[k];
                if (p.life <= 0) {
                    p.x = x;
                    p.z = z;
                    p.h = h;
                    p.vx = rnd.nextInt(141) - 70;
                    p.vz = rnd.nextInt(200) - 60;
                    p.vh = 40 + rnd.nextInt(130);
                    p.maxLife = 0.45f + rnd.nextInt(40) / 100f;
                    p.life = p.maxLife;
                    p.size = 1.5f + rnd.nextInt(25) / 10f;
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
            p.z += (p.vz - vCur * 0.85f) * dt;
            p.vh -= 320f * dt;
            p.h += p.vh * dt;
            if (p.h < 0) {
                p.h = 0;
                p.vh *= -0.3f;
            }
        }
    }

    private boolean laneBusy(int lane) {
        for (int i = 0; i < MAX_OBJS; i++) {
            Obj o = objs[i];
            if (o.active && o.lane == lane && o.z > Z_SPAWN - 130f) return true;
        }
        return false;
    }

    private boolean laneHasObstacleNear(int lane) {
        for (int i = 0; i < MAX_OBJS; i++) {
            Obj o = objs[i];
            if (o.active && o.lane == lane && o.type <= T_TRUCK && o.z < 360f) return true;
        }
        return false;
    }

    private int freeSlots() {
        int n = 0;
        for (int i = 0; i < MAX_OBJS; i++) if (!objs[i].active) n++;
        return n;
    }

    private void place(int type, int lane, float z) {
        for (int i = 0; i < MAX_OBJS; i++) {
            Obj o = objs[i];
            if (o.active) continue;
            o.active = true;
            o.near = false;
            o.type = type;
            o.lane = lane;
            o.spin = rnd.nextFloat() * 6f;
            switch (type) {
                case T_CAR:
                    o.w = 34f;
                    o.l = 40f;
                    break;
                case T_TRUCK:
                    o.w = 40f;
                    o.l = 80f;
                    break;
                default:
                    o.w = 16f;
                    o.l = 16f;
                    break;
            }
            o.x = laneCenter(lane);
            o.z = z;
            o.style = rnd.nextInt(4);
            o.color = Cars.MODELS[rnd.nextInt(Cars.COUNT)].body;
            return;
        }
    }

    private boolean trySpawn() {
        if (freeSlots() < 3) return false;
        int roll = rnd.nextInt(100);
        int type;
        if (roll < 8) type = (nitro < 75f) ? T_NITRO : T_COIN;
        else if (roll < 24) type = T_COIN;
        else if (level >= 2 && roll < 48) type = T_TRUCK;
        else type = T_CAR;

        int start = rnd.nextInt(LANES);
        for (int k = 0; k < LANES; k++) {
            int lane = (start + k) % LANES;
            if (laneBusy(lane)) continue;
            if (type <= T_TRUCK) {                    // لازم تفضل حارتين فاضيين على الأقل
                int free = 0;
                for (int l = 0; l < LANES; l++) {
                    if (l != lane && !laneHasObstacleNear(l)) free++;
                }
                if (free < 2) continue;
            }
            if (type == T_COIN) {
                for (int i = 0; i < 3; i++) place(T_COIN, lane, Z_SPAWN + i * 42f);
            } else {
                place(type, lane, Z_SPAWN);
            }
            return true;
        }
        return false;
    }

    private float calcGap() {
        float g = 190f - level * 9f;
        if (g < 90f) g = 90f;
        return g + rnd.nextInt(60);
    }

    private void crash(Obj o) {
        lives--;
        burst(px, -10f, 12f, 26, 0xFFFF8A1F, 0xFFFFDC28);
        burst(px, -10f, 12f, 10, 0xFFFFFFFF, 0xFFDC1E1E);
        shakeTimer = 0.45f;
        invTimer = 2.0f;
        vCur = Math.max(110f, vCur * st.crashKeep);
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
        st = Cars.stats(profile.selected, profile.lv[profile.selected]);
        px = ROAD_W / 2f;
        vx = 0;
        vCur = 0;
        scrollZ = 0;
        dist = 0;
        bonus = 0;
        passed = 0;
        runCoins = 0;
        nearCount = 0;
        lives = st.lives;
        maxLives = st.lives;
        nitro = 100f;
        nitroLocked = false;
        turbo = false;
        prevTurbo = false;
        turboArmed = false;
        invTimer = shakeTimer = dyingTimer = bannerTimer = nearTimer = 0;
        dying = false;
        newBest = false;
        level = 1;
        lastLevel = 1;
        spawnAccum = -120f;
        spawnGap = 180f;
        for (int i = 0; i < MAX_OBJS; i++) objs[i].active = false;
        for (int i = 0; i < MAX_PARTS; i++) parts[i].life = 0;
        state = State.PLAY;
    }

    /** بيحسب المكافأة ويحدّث أفضل نتيجة ويحفظ. */
    private void finishRun() {
        int sc = currentScore();
        newBest = false;
        if (sc > profile.best) {
            profile.best = sc;
            newBest = true;
        }
        overReward = sc / 10;
        profile.coins += overReward;
        profile.save();
    }

    private void endGame() {
        finishRun();
        state = State.OVER;
        overAtMs = System.currentTimeMillis();
        sfx.over();
    }

    public synchronized void update(float dt) {
        menuT += dt;
        if (toastTimer > 0) toastTimer -= dt;
        if (resetArmed) {
            resetTimer -= dt;
            if (resetTimer <= 0) resetArmed = false;
        }
        sfx.setEngine(state == State.PLAY && !dying, vCur, turbo);
        if (state != State.PLAY) return;

        // ----- المستوى والسرعة الأساسية -----
        level = 1 + (int) ((dist / 20f) / LEVEL_METERS);
        if (level != lastLevel) {
            lastLevel = level;
            bannerText = "LEVEL " + level;
            bannerTimer = 1.5f;
            sfx.level();
        }
        int lv = Math.min(level - 1, 10);
        float base = st.cruise + lv * 12f;

        // ----- التيربو -----
        if (!inTurbo) turboArmed = true;
        boolean want = inTurbo && turboArmed && !dying;
        if (nitroLocked && nitro >= 25f) nitroLocked = false;
        turbo = want && !nitroLocked && nitro > 0;
        if (turbo) {
            nitro -= st.nitroDrain * dt;
            if (nitro <= 0) {
                nitro = 0;
                nitroLocked = true;
                turbo = false;
            }
        } else {
            nitro = Math.min(100f, nitro + st.nitroRegen * dt);
        }
        if (turbo && !prevTurbo) sfx.turbo();
        prevTurbo = turbo;

        // ----- السرعة -----
        float vTarget = dying ? 0f : base * (turbo ? st.turboMul : 1f);
        float rate = (vTarget > vCur) ? st.accel : 300f;
        if (vCur < vTarget) vCur = Math.min(vTarget, vCur + rate * dt);
        else vCur = Math.max(vTarget, vCur - rate * dt);

        // ----- التوجيه -----
        int dir = 0;
        if (!dying) {
            if (inLeft) dir -= 1;
            if (inRight) dir += 1;
        }
        float vxT = dir * st.latMax * (turbo ? 1.1f : 1f);
        float a = st.latAccel * dt;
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
        scrollZ += scroll;
        if (scrollZ > 9240f) scrollZ -= 9240f;       // 9240 = مضاعف مشترك لـ 44 و 70 و 120 (أنماط الطريق)

        // ----- ظهور حاجات جديدة -----
        if (!dying) {
            spawnAccum += scroll;
            if (spawnAccum >= spawnGap) {
                if (trySpawn()) {
                    spawnAccum = 0;
                    spawnGap = calcGap();
                } else {
                    spawnAccum = spawnGap - 25f;
                }
            }
        }

        // ----- الأجسام والتصادم -----
        for (int i = 0; i < MAX_OBJS; i++) {
            Obj o = objs[i];
            if (!o.active) continue;
            o.z -= (vCur - LANE_SPEED[o.lane]) * dt;

            if (o.z < -70f) {                      // عدّت من غير خبطة
                if (o.type <= T_TRUCK) {
                    passed++;
                    bonus += 10;
                }
                o.active = false;
                continue;
            }
            if (o.z > Z_SPAWN + 400f) {
                o.active = false;
                continue;
            }
            if (dying) continue;

            float dx = Math.abs(o.x - px);
            float dz = Math.abs(o.z);
            if (o.type <= T_TRUCK) {
                float hitW = (PLAYER_W + o.w) * 0.43f;
                float hitL = (PLAYER_L + o.l) * 0.5f * 0.85f;
                if (invTimer <= 0 && dx < hitW && dz < hitL) {
                    crash(o);
                    continue;
                }
                if (!o.near && o.z < 0f) {          // Near miss
                    o.near = true;
                    if (invTimer <= 0 && dx < hitW + 14f) {
                        nearCount++;
                        bonus += 5;
                        nearTimer = 0.9f;
                        sfx.near();
                    }
                }
            } else if (dx < 20f && dz < 24f) {
                if (o.type == T_COIN) {
                    profile.coins += COIN_VALUE;
                    runCoins += COIN_VALUE;
                    burst(o.x, o.z, 12f, 8, 0xFFFFC83D, 0xFFFFFFFF);
                    sfx.coin();
                } else {
                    nitro = Math.min(100f, nitro + 35f);
                    burst(o.x, o.z, 12f, 8, 0xFF3DE08A, 0xFFFFFFFF);
                    sfx.nitro();
                }
                o.active = false;
            }
        }

        // ----- المؤقتات -----
        if (invTimer > 0) invTimer -= dt;
        if (shakeTimer > 0) shakeTimer -= dt;
        if (bannerTimer > 0) bannerTimer -= dt;
        if (nearTimer > 0) nearTimer -= dt;
        updateParticles(dt);

        if (dying) {
            dyingTimer -= dt;
            if (dyingTimer <= 0) endGame();
        }
    }
}
