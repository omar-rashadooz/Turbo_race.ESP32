package com.rashadooz.carrace;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Random;

/**
 * كل الرسم هنا. بنرسم في إحداثيات منطقية 320x240 (زي شاشة ESP32 بالظبط)،
 * والـ GameView هو اللي بيكبّر الرسم على شاشة الموبايل.
 */
public class Renderer {

    // ===== نفس ألوان نسخة ESP32 =====
    static final int C_BLACK = Color.rgb(0, 0, 0);
    static final int C_WHITE = Color.rgb(255, 255, 255);
    static final int C_ROAD = Color.rgb(44, 44, 50);
    static final int C_DASH = Color.rgb(230, 230, 230);
    static final int C_RED = Color.rgb(220, 30, 30);
    static final int C_ORANGE = Color.rgb(255, 140, 0);
    static final int C_YELLOW = Color.rgb(255, 220, 40);
    static final int C_GREEN = Color.rgb(40, 210, 80);
    static final int C_CYAN = Color.rgb(60, 220, 255);
    static final int C_BLUE = Color.rgb(30, 90, 255);
    static final int C_GLASS = Color.rgb(130, 215, 255);
    static final int C_HEAD = Color.rgb(255, 245, 160);
    static final int C_TAIL = Color.rgb(255, 40, 40);
    static final int C_TRAILER = Color.rgb(205, 205, 212);
    static final int C_GOLD = Color.rgb(255, 205, 30);
    static final int C_GOLD_DK = Color.rgb(190, 130, 10);
    static final int C_PANEL = Color.rgb(14, 16, 28);
    static final int C_GRAY = Color.rgb(140, 150, 170);
    static final int C_STREAK = Color.rgb(120, 120, 145);
    static final int C_DARKRED = Color.rgb(70, 0, 0);

    private static final int ROAD_X = Game.ROAD_X;
    private static final int ROAD_W = Game.ROAD_W;
    private static final int ROAD_H = Game.ROAD_H;
    private static final int RX = ROAD_X + ROAD_W + 8;   // بداية نصوص الـ HUD اليمين

    private final Paint p = new Paint();
    private final Paint tp = new Paint();
    private final RectF rf = new RectF();
    private final Path path = new Path();
    private final Random rnd = new Random();

    public Renderer() {
        p.setAntiAlias(false);
        p.setStyle(Paint.Style.FILL);
        tp.setAntiAlias(true);
        tp.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    // =====================================================================
    //                            أدوات رسم
    // =====================================================================
    static int dim(int color, int pct) {
        int r = Color.red(color) * pct / 100;
        int g = Color.green(color) * pct / 100;
        int b = Color.blue(color) * pct / 100;
        return Color.rgb(r, g, b);
    }

    private void rect(Canvas c, float x, float y, float w, float h, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawRect(x, y, x + w, y + h, p);
    }

    private void rrect(Canvas c, float x, float y, float w, float h, float r, int col) {
        rf.set(x, y, x + w, y + h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawRoundRect(rf, r, r, p);
    }

    private void strokeRect(Canvas c, float x, float y, float w, float h, int col) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(col);
        c.drawRect(x + 0.5f, y + 0.5f, x + w - 0.5f, y + h - 0.5f, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void strokeRRect(Canvas c, float x, float y, float w, float h, float r, int col) {
        rf.set(x + 0.5f, y + 0.5f, x + w - 0.5f, y + h - 0.5f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(col);
        c.drawRoundRect(rf, r, r, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void circle(Canvas c, float cx, float cy, float r, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawCircle(cx, cy, r, p);
    }

    private void tri(Canvas c, float x0, float y0, float x1, float y1, float x2, float y2, int col) {
        path.reset();
        path.moveTo(x0, y0);
        path.lineTo(x1, y1);
        path.lineTo(x2, y2);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawPath(path, p);
    }

    /** نص بنفس مقاس خط Adafruit: حرف عرضه 6*size وطوله 8*size. */
    private void text(Canvas c, String s, float x, float y, int size, int col) {
        tp.setTextSize(10f * size);
        tp.setColor(col);
        c.drawText(s, x, y + 7.5f * size, tp);
    }

    private void textCenter(Canvas c, String s, float cx, float y, int size, int col) {
        float w = s.length() * 6f * size;
        text(c, s, cx - w / 2f, y, size, col);
    }

    // =====================================================================
    //                              Sprites
    // =====================================================================
    private void drawCar(Canvas c, int x, int y, int body, boolean player) {
        final int w = Game.CAR_W, h = Game.CAR_H;
        // العجل
        rect(c, x - 3, y + 6, 4, 11, C_BLACK);
        rect(c, x + w - 1, y + 6, 4, 11, C_BLACK);
        rect(c, x - 3, y + h - 17, 4, 11, C_BLACK);
        rect(c, x + w - 1, y + h - 17, 4, 11, C_BLACK);
        // الجسم + الكابينة
        rrect(c, x, y, w, h, 6, body);
        rect(c, x + 4, y + 10, w - 8, h - 20, dim(body, 70));
        // الازاز
        rect(c, x + 5, y + 10, w - 10, 9, C_GLASS);
        rect(c, x + 5, y + h - 18, w - 10, 7, C_GLASS);
        // النور
        rect(c, x + 3, y + 1, 6, 3, C_HEAD);
        rect(c, x + w - 9, y + 1, 6, 3, C_HEAD);
        rect(c, x + 3, y + h - 4, 6, 3, C_TAIL);
        rect(c, x + w - 9, y + h - 4, 6, 3, C_TAIL);
        if (player) {
            rect(c, x + w / 2 - 2, y + 2, 4, 8, C_WHITE);
            rect(c, x + w / 2 - 2, y + h - 9, 4, 7, C_WHITE);
        }
    }

    private void drawTruck(Canvas c, int x, int y, int cab) {
        final int w = Game.TRUCK_W, h = Game.TRUCK_H;
        // العجل
        rect(c, x - 3, y + 8, 4, 12, C_BLACK);
        rect(c, x + w - 1, y + 8, 4, 12, C_BLACK);
        rect(c, x - 3, y + h - 34, 4, 12, C_BLACK);
        rect(c, x + w - 1, y + h - 34, 4, 12, C_BLACK);
        rect(c, x - 3, y + h - 18, 4, 12, C_BLACK);
        rect(c, x + w - 1, y + h - 18, 4, 12, C_BLACK);
        // الصندوق
        rect(c, x, y + 25, w, h - 25, C_TRAILER);
        strokeRect(c, x, y + 25, w, h - 25, dim(C_TRAILER, 60));
        for (int yy = y + 37; yy < y + h - 4; yy += 12) {
            rect(c, x + 2, yy, w - 4, 1, dim(C_TRAILER, 75));
        }
        // الكابينة
        rrect(c, x + 1, y, w - 2, 25, 5, cab);
        rect(c, x + 5, y + 4, w - 10, 9, C_GLASS);
        rect(c, x + 3, y + 1, 6, 3, C_HEAD);
        rect(c, x + w - 9, y + 1, 6, 3, C_HEAD);
        rect(c, x + 2, y + h - 4, 6, 3, C_TAIL);
        rect(c, x + w - 8, y + h - 4, 6, 3, C_TAIL);
    }

    private void drawCoin(Canvas c, int cx, int cy) {
        double ph = System.currentTimeMillis() / 170.0;
        int w = 4 + (int) (12.0 * Math.abs(Math.cos(ph)));   // دوران العملة
        rrect(c, cx - w / 2f, cy - 8, w, 16, w / 2f, C_GOLD);
        if (w > 8) strokeRRect(c, cx - w / 2f + 2, cy - 6, w - 4, 12, (w - 4) / 2f, C_GOLD_DK);
    }

    private void drawNitroCan(Canvas c, int cx, int cy) {
        rrect(c, cx - 8, cy - 11, 16, 22, 4, C_GREEN);
        strokeRRect(c, cx - 8, cy - 11, 16, 22, 4, C_WHITE);
        text(c, "N", cx - 3, cy - 4, 1, C_WHITE);
    }

    private void drawHeart(Canvas c, int x, int y, int col) {
        circle(c, x + 3.5f, y + 3.5f, 3.5f, col);
        circle(c, x + 8.5f, y + 3.5f, 3.5f, col);
        tri(c, x, y + 4, x + 12, y + 4, x + 6, y + 12, col);
    }

    // =====================================================================
    //                              الشاشات
    // =====================================================================
    public void draw(Canvas c, Game g) {
        switch (g.state) {
            case TITLE:
                drawTitle(c, g);
                break;
            case PLAY:
            case PAUSE:
                drawRoad(c, g);
                drawHud(c, g);
                if (g.state == Game.State.PAUSE) drawPauseBox(c);
                break;
            case OVER:
                drawGameOver(c, g);
                break;
        }
    }

    private void drawTitle(Canvas c, Game g) {
        rect(c, 0, 0, Game.SCREEN_W, Game.SCREEN_H, C_BLACK);
        textCenter(c, "CAR RACE", 160, 27, 4, C_RED);
        textCenter(c, "CAR RACE", 160, 24, 4, C_CYAN);
        textCenter(c, "TURBO EDITION", 160, 66, 2, C_GOLD);
        drawCar(c, 145, 98, C_BLUE, true);
        textCenter(c, "LEFT / RIGHT : Steer", 160, 152, 1, C_GRAY);
        textCenter(c, "TURBO (hold) : Boost", 160, 166, 1, C_GRAY);
        textCenter(c, "II : Pause", 160, 180, 1, C_GRAY);
        textCenter(c, "BEST: " + g.best, 160, 194, 2, C_GOLD);
        if ((System.currentTimeMillis() / 500) % 2 == 0) {
            textCenter(c, "TAP TO START", 160, 216, 2, C_WHITE);
        }
        text(c, g.sfx.enabled ? "SOUND: ON" : "SOUND: OFF", 252, 6, 1, C_GRAY);
    }

    private void drawRoad(Canvas c, Game g) {
        int ox = 0, oy = 0;
        if (g.shakeTimer > 0) {
            int m = (int) (g.shakeTimer * 14f) + 1;
            ox = rnd.nextInt(2 * m + 1) - m;
            oy = rnd.nextInt(2 * m + 1) - m;
        }

        c.save();
        c.translate(ROAD_X, 0);
        c.clipRect(0, 0, ROAD_W, ROAD_H);

        rect(c, 0, 0, ROAD_W, ROAD_H, C_ROAD);

        // حواف الطريق (Rumble strips)
        int off = (int) (g.scrollY % 32f);
        for (int y = -32 + off; y < ROAD_H; y += 32) {
            rect(c, ox, y + oy, 5, 16, C_RED);
            rect(c, ROAD_W - 5 + ox, y + oy, 5, 16, C_RED);
            rect(c, ox, y + 16 + oy, 5, 16, C_WHITE);
            rect(c, ROAD_W - 5 + ox, y + 16 + oy, 5, 16, C_WHITE);
        }
        rect(c, 6 + ox, 0, 1, ROAD_H, dim(C_DASH, 55));
        rect(c, ROAD_W - 7 + ox, 0, 1, ROAD_H, dim(C_DASH, 55));

        // خطوط الحارات
        int off2 = (int) (g.scrollY % 44f);
        for (int y = -44 + off2; y < ROAD_H; y += 44) {
            rect(c, 58 + ox, y + oy, 4, 22, C_DASH);
            rect(c, 118 + ox, y + oy, 4, 22, C_DASH);
        }

        // خطوط السرعة وقت التيربو
        if (g.turbo) {
            for (int i = 0; i < 7; i++) {
                rect(c, 10 + rnd.nextInt(ROAD_W - 20), rnd.nextInt(ROAD_H), 1, 18 + rnd.nextInt(24), C_STREAK);
            }
        }

        // العربيات والحاجات اللي على الطريق
        for (int i = 0; i < Game.MAX_OBJS; i++) {
            Game.Obj o = g.objs[i];
            if (!o.active) continue;
            int x = (int) o.x + ox, y = (int) o.y + oy;
            switch (o.type) {
                case Game.T_CAR:
                    drawCar(c, x, y, o.color, false);
                    break;
                case Game.T_TRUCK:
                    drawTruck(c, x, y, o.color);
                    break;
                case Game.T_COIN:
                    drawCoin(c, x + o.w / 2, y + o.h / 2);
                    break;
                default:
                    drawNitroCan(c, x + o.w / 2, y + o.h / 2);
                    break;
            }
        }

        // عربية اللاعب (بتومض وهي محصّنة)
        boolean visible = !g.dying && (g.invTimer <= 0 || ((int) (g.invTimer * 12f) % 2 == 0));
        if (visible) {
            int x = (int) g.px + ox, y = (int) Game.PLAYER_Y + oy;
            if (g.turbo) {   // لهب العادم
                int fl = 10 + rnd.nextInt(10);
                tri(c, x + 6, y + Game.CAR_H - 2, x + Game.CAR_W - 6, y + Game.CAR_H - 2,
                        x + Game.CAR_W / 2f, y + Game.CAR_H + fl, C_ORANGE);
                tri(c, x + 11, y + Game.CAR_H - 2, x + Game.CAR_W - 11, y + Game.CAR_H - 2,
                        x + Game.CAR_W / 2f, y + Game.CAR_H + fl / 2f, C_YELLOW);
            }
            drawCar(c, x, y, C_BLUE, true);
        }

        // الشرر والانفجارات
        for (int i = 0; i < Game.MAX_PARTS; i++) {
            Game.Particle pt = g.parts[i];
            if (pt.life > 0) rect(c, (int) pt.x + ox, (int) pt.y + oy, 3, 3, pt.color);
        }

        // لافتة المستوى
        if (g.bannerTimer > 0 && ((int) (g.bannerTimer * 6f) % 2 == 0)) {
            textCenter(c, "LEVEL " + g.level, ROAD_W / 2f, 40, 2, C_GOLD);
        }

        c.restore();
    }

    private void drawHud(Canvas c, Game g) {
        rect(c, 0, 0, ROAD_X, Game.SCREEN_H, C_PANEL);
        rect(c, ROAD_X + ROAD_W, 0, Game.SCREEN_W - ROAD_X - ROAD_W, Game.SCREEN_H, C_PANEL);
        rect(c, ROAD_X - 1, 0, 1, Game.SCREEN_H, C_GRAY);
        rect(c, ROAD_X + ROAD_W, 0, 1, Game.SCREEN_H, C_GRAY);

        text(c, "SCORE", 6, 8, 1, C_GRAY);
        text(c, "BEST", 6, 68, 1, C_GRAY);
        text(c, "LEVEL", 6, 128, 1, C_GRAY);
        text(c, "SPEED", RX, 8, 1, C_GRAY);
        text(c, "km/h", RX, 40, 1, C_GRAY);
        text(c, "LIVES", RX, 68, 1, C_GRAY);
        text(c, "NITRO", RX, 118, 1, C_GRAY);

        text(c, String.valueOf(Math.min(g.currentScore(), 99999)), 6, 22, 2, C_WHITE);
        text(c, String.valueOf(Math.min(g.best, 99999)), 6, 82, 2, C_GOLD);
        text(c, String.valueOf(g.level), 6, 142, 2, C_CYAN);

        int kmh = (int) (g.vCur * 0.6f);
        text(c, String.valueOf(kmh), RX, 22, 2, g.turbo ? C_ORANGE : C_WHITE);

        for (int i = 0; i < 3; i++) {
            drawHeart(c, RX + i * 18, 82, i < g.lives ? C_RED : dim(C_GRAY, 35));
        }

        // شريط النيترو
        int bx = RX + 10, by = 130, bw = 24, bh = 100, inner = bh - 2;
        strokeRect(c, bx, by, bw, bh, C_GRAY);
        rect(c, bx + 1, by + 1, bw - 2, inner, C_BLACK);
        int fill = (int) (g.nitro * inner / 100f);
        int col = g.nitroLocked ? C_RED : (g.nitro < 30f ? C_ORANGE : (g.turbo ? C_CYAN : C_GREEN));
        if (fill > 0) rect(c, bx + 1, by + 1 + inner - fill, bw - 2, fill, col);
    }

    private void drawPauseBox(Canvas c) {
        float x = ROAD_X + 15, y = 90;
        rrect(c, x, y, 150, 60, 8, C_BLACK);
        strokeRRect(c, x, y, 150, 60, 8, C_WHITE);
        textCenter(c, "PAUSED", 160, y + 10, 2, C_WHITE);
        textCenter(c, "TAP to resume", 160, y + 38, 1, C_GRAY);
    }

    private void drawGameOver(Canvas c, Game g) {
        rect(c, 0, 0, Game.SCREEN_W, Game.SCREEN_H, C_DARKRED);
        textCenter(c, "CRASHED!", 160, 30, 4, C_WHITE);
        textCenter(c, "Score: " + g.currentScore(), 160, 88, 3, C_YELLOW);
        textCenter(c, "Best: " + g.best, 160, 126, 2, C_WHITE);
        if (g.newBest) textCenter(c, "NEW BEST!", 160, 150, 2, C_GOLD);
        textCenter(c, "Distance " + (int) (g.dist / 20f) + "m   Cars passed " + g.passed, 160, 180, 1, C_GRAY);
        textCenter(c, "TAP TO PLAY AGAIN", 160, 205, 2, C_WHITE);
    }
}
