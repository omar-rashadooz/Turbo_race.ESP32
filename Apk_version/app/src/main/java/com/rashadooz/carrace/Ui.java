package com.rashadooz.carrace;

import android.graphics.RectF;

/**
 * أماكن كل الأزرار بإحداثيات "افتراضية": الارتفاع ثابت 360، والعرض بيتحدد حسب نسبة شاشة الموبايل.
 * الـ Renderer بيرسم بيها، والـ GameView بيستخدمها لاكتشاف اللمس، فالاتنين دايماً متطابقين.
 */
public final class Ui {

    public static final float VH = 360f;
    public static final int SETTINGS_ROWS = 6;

    public float vw = 600f;

    // القائمة الرئيسية: START / GARAGE / SETTINGS / QUIT / DEVELOPER ACCOUNT
    public final RectF[] menu = rects(5);

    // الجراج
    public final RectF gBack = new RectF();
    public final RectF gPrev = new RectF();
    public final RectF gNext = new RectF();
    public final RectF gAction = new RectF();
    public final RectF[] gRow = rects(Cars.PARTS);
    public final RectF[] gUp = rects(Cars.PARTS);
    public float garageCx, garagePx, garagePw;

    // الإعدادات
    public final RectF sBack = new RectF();
    public final RectF[] sRow = rects(SETTINGS_ROWS);

    // نهاية الجولة والـ Pause
    public final RectF overCard = new RectF();
    public final RectF[] over = rects(3);        // RETRY / GARAGE / MENU
    public final RectF pauseCard = new RectF();
    public final RectF[] pause = rects(2);       // RESUME / MENU

    // أزرار اللعب
    public final RectF ctlLeft = new RectF();
    public final RectF ctlRight = new RectF();
    public final RectF ctlPause = new RectF();
    public float turboCx, turboCy, turboR;

    private static RectF[] rects(int n) {
        RectF[] r = new RectF[n];
        for (int i = 0; i < n; i++) r[i] = new RectF();
        return r;
    }

    public void layout(float w) {
        vw = w;

        // ---- القائمة الرئيسية (عمود على اليمين) ----
        float bw = Math.min(230f, w * 0.44f);
        float bx = w - 28f - bw;
        float bh = 40f, gap = 9f, by = 74f;
        for (int i = 0; i < 5; i++) {
            float y = by + i * (bh + gap);
            menu[i].set(bx, y, bx + bw, y + bh);
        }

        // ---- الجراج ----
        gBack.set(14, 12, 58, 56);
        garageCx = w * 0.26f;
        gPrev.set(garageCx - 118, 150, garageCx - 78, 190);
        gNext.set(garageCx + 78, 150, garageCx + 118, 190);
        garagePx = w * 0.55f;
        garagePw = w - garagePx - 16f;
        for (int i = 0; i < Cars.PARTS; i++) {
            float y = 66 + i * 46;
            gRow[i].set(garagePx, y, garagePx + garagePw, y + 42);
            gUp[i].set(garagePx + garagePw - 84, y + 6, garagePx + garagePw - 6, y + 36);
        }
        gAction.set(garagePx, 302, garagePx + garagePw, 346);

        // ---- الإعدادات ----
        sBack.set(14, 12, 58, 56);
        float sw = Math.min(440f, w - 80f);
        float sx = (w - sw) / 2f;
        for (int i = 0; i < SETTINGS_ROWS; i++) {
            float y = 66 + i * 43;
            sRow[i].set(sx, y, sx + sw, y + 37);
        }

        // ---- نهاية الجولة ----
        float cw = 350f;
        overCard.set((w - cw) / 2f, 42, (w + cw) / 2f, 318);
        float obw = (cw - 28f - 16f) / 3f;
        for (int i = 0; i < 3; i++) {
            float x = overCard.left + 14f + i * (obw + 8f);
            over[i].set(x, overCard.bottom - 54f, x + obw, overCard.bottom - 14f);
        }

        // ---- Pause ----
        pauseCard.set((w - 270f) / 2f, 84, (w + 270f) / 2f, 276);
        pause[0].set(pauseCard.left + 34, pauseCard.top + 84, pauseCard.right - 34, pauseCard.top + 126);
        pause[1].set(pauseCard.left + 34, pauseCard.top + 136, pauseCard.right - 34, pauseCard.top + 178);

        // ---- أزرار اللعب ----
        float m = 16f, pad = 62f;
        ctlLeft.set(m, VH - m - pad, m + pad, VH - m);
        ctlRight.set(m + pad + 12f, VH - m - pad, m + 2 * pad + 12f, VH - m);
        turboR = 46f;
        turboCx = w - m - turboR;
        turboCy = VH - m - turboR;
        ctlPause.set(w - 54f, 14, w - 14f, 54);
    }

    public static boolean hit(RectF r, float x, float y, float pad) {
        return x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad;
    }
}
