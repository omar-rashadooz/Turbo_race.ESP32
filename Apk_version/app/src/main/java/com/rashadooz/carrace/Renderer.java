package com.rashadooz.carrace;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Random;

/**
 * كل الرسم هنا بإحداثيات "افتراضية" (الارتفاع 360). الـ GameView بيكبّرها على شاشة الموبايل.
 *
 * المنظور 3D: كاميرا خلف العربية. أي نقطة (x, z) في العالم بتتحول لشاشة بالمعادلة:
 *   s = C / (z + C)        (مقياس العمق)
 *   screenY = horizon + K * s
 *   screenX = center + (x - roadCenter - camX) * XS * s
 * والعربيات بتترسم من الخلف (Rear view) بحجم يتناسب مع s.
 */
public class Renderer {

    static final float CAMC = 140f;      // مسافة الكاميرا
    static final float YH = 112f;        // خط الأفق
    static final float K = 178f;         // ارتفاع الكاميرا (بالبكسل)
    static final float XS = 1.15f;       // تكبير العرض
    static final float VH = 360f;

    static final int WHITE = 0xFFFFFFFF;
    static final int BLACK = 0xFF000000;
    static final int CYAN = 0xFF35E0FF;
    static final int MAG = 0xFFFF2D95;
    static final int GOLD = 0xFFFFC83D;
    static final int ORANGE = 0xFFFF8A1F;
    static final int RED = 0xFFFF3B4E;
    static final int GREEN = 0xFF3DE08A;
    static final int GRAY = 0xFF9AA6C4;
    static final int NAVY = 0xFF080B22;

    private final Paint p = new Paint();
    private final Paint tp = new Paint();
    private final RectF rf = new RectF();
    private final Path path = new Path();
    private final Random rnd = new Random();
    private final Typeface tfBold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
    private final Typeface tfItalic = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC);
    private final Typeface tfReg = Typeface.DEFAULT;

    private float vw;
    private float camX;
    private final float[] bX = new float[64];
    private final float[] bW = new float[64];
    private final float[] bH = new float[64];
    private int bN;
    private final int[] order = new int[Game.MAX_OBJS + 1];
    private final float[] ozr = new float[Game.MAX_OBJS + 1];

    public Renderer() {
        p.setAntiAlias(true);
        tp.setAntiAlias(true);
        Random r = new Random(11);
        float x = 0;
        int i = 0;
        while (x < 960f && i < 64) {
            float w = 14 + r.nextInt(22);
            bX[i] = x;
            bW[i] = w;
            bH[i] = 14 + r.nextInt(52);
            x += w + r.nextInt(4);
            i++;
        }
        bN = i;
    }

    // =====================================================================
    //                              أدوات
    // =====================================================================
    static int a(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    static int lighten(int color, int pct) {
        int r = Math.min(255, ((color >> 16) & 255) * pct / 100);
        int g = Math.min(255, ((color >> 8) & 255) * pct / 100);
        int b = Math.min(255, (color & 255) * pct / 100);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static float S(float z) {
        return CAMC / (z + CAMC);
    }

    private float X(float wx, float s) {
        return vw * 0.5f + (wx - Game.ROAD_W * 0.5f - camX) * XS * s;
    }

    private static float Y(float s) {
        return YH + K * s;
    }

    private void rect(Canvas c, float l, float t, float r, float b, int col) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawRect(l, t, r, b, p);
    }

    private void rrect(Canvas c, float l, float t, float r, float b, float rad, int col) {
        rf.set(l, t, r, b);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawRoundRect(rf, rad, rad, p);
    }

    private void rrectGrad(Canvas c, float l, float t, float r, float b, float rad, int c0, int c1) {
        rf.set(l, t, r, b);
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, t, 0, b, c0, c1, Shader.TileMode.CLAMP));
        c.drawRoundRect(rf, rad, rad, p);
        p.setShader(null);
    }

    private void rectGrad(Canvas c, float l, float t, float r, float b, int c0, int c1) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, t, 0, b, c0, c1, Shader.TileMode.CLAMP));
        c.drawRect(l, t, r, b, p);
        p.setShader(null);
    }

    private void strokeRR(Canvas c, float l, float t, float r, float b, float rad, int col, float w) {
        rf.set(l, t, r, b);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(col);
        c.drawRoundRect(rf, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void oval(Canvas c, float l, float t, float r, float b, int col) {
        rf.set(l, t, r, b);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawOval(rf, p);
    }

    private void circle(Canvas c, float cx, float cy, float r, int col) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawCircle(cx, cy, r, p);
    }

    private void line(Canvas c, float x0, float y0, float x1, float y1, int col, float w) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(col);
        c.drawLine(x0, y0, x1, y1, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void poly(Canvas c, int col, float... pts) {
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        path.close();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawPath(path, p);
    }

    private void polyGrad(Canvas c, float y0, float y1, int c0, int c1, float... pts) {
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, y0, 0, y1, c0, c1, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }

    /** align: 0 شمال، 1 وسط، 2 يمين. y = خط الأساس. */
    private void text(Canvas c, String s, float x, float y, float size, int col, int align, Typeface tf) {
        tp.setShader(null);
        tp.setTypeface(tf);
        tp.setTextSize(size);
        tp.setColor(col);
        tp.setTextAlign(align == 0 ? Paint.Align.LEFT : (align == 1 ? Paint.Align.CENTER : Paint.Align.RIGHT));
        c.drawText(s, x, y, tp);
    }

    private void textGrad(Canvas c, String s, float x, float y, float size, int c0, int c1, int align, Typeface tf) {
        tp.setTypeface(tf);
        tp.setTextSize(size);
        tp.setColor(WHITE);
        tp.setTextAlign(align == 0 ? Paint.Align.LEFT : (align == 1 ? Paint.Align.CENTER : Paint.Align.RIGHT));
        tp.setShader(new LinearGradient(0, y - size * 0.8f, 0, y, c0, c1, Shader.TileMode.CLAMP));
        c.drawText(s, x, y, tp);
        tp.setShader(null);
    }

    private void glass(Canvas c, float l, float t, float r, float b, float rad, int accent) {
        rrect(c, l, t, r, b, rad, 0xB0101834);
        strokeRR(c, l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, rad, a(WHITE, 38), 1f);
        if (accent != 0) rrect(c, l, t + 9, l + 3, b - 9, 1.5f, accent);
    }

    /** kind: 0 أساسي، 1 زجاجي، 2 خطر، 3 ذهبي، 4 معطّل، 5 أخضر (مختار). */
    private void button(Canvas c, RectF r, String label, int kind, float size) {
        float rad = r.height() / 2f;
        int tc = WHITE;
        switch (kind) {
            case 0:
                rrectGrad(c, r.left, r.top, r.right, r.bottom, rad, CYAN, 0xFF2A6BFF);
                break;
            case 1:
                rrect(c, r.left, r.top, r.right, r.bottom, rad, 0xA0101834);
                strokeRR(c, r.left + 1, r.top + 1, r.right - 1, r.bottom - 1, rad, a(CYAN, 170), 1.6f);
                break;
            case 2:
                rrect(c, r.left, r.top, r.right, r.bottom, rad, 0xA02A0E1A);
                strokeRR(c, r.left + 1, r.top + 1, r.right - 1, r.bottom - 1, rad, a(RED, 200), 1.6f);
                break;
            case 3:
                rrectGrad(c, r.left, r.top, r.right, r.bottom, rad, 0xFFFFD25A, 0xFFFF9A1F);
                tc = 0xFF2A1408;
                break;
            case 5:
                rrectGrad(c, r.left, r.top, r.right, r.bottom, rad, 0xFF3DE08A, 0xFF16A35E);
                break;
            default:
                rrect(c, r.left, r.top, r.right, r.bottom, rad, 0x66202840);
                strokeRR(c, r.left + 1, r.top + 1, r.right - 1, r.bottom - 1, rad, a(GRAY, 90), 1.2f);
                tc = a(GRAY, 200);
                break;
        }
        if (kind == 0 || kind == 3 || kind == 5) {
            rrect(c, r.left + 2, r.top + 2, r.right - 2, r.centerY(), rad - 2, a(WHITE, 46));   // لمعة
        }
        if (label != null) text(c, label, r.centerX(), r.centerY() + size * 0.36f, size, tc, 1, tfBold);
    }

    private void coinIcon(Canvas c, float cx, float cy, float r) {
        circle(c, cx, cy, r + 2, a(GOLD, 70));
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, cy - r, 0, cy + r, 0xFFFFF2A8, 0xFFE0A100, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, r * 0.18f));
        p.setColor(a(0xFFA86A00, 200));
        c.drawCircle(cx, cy, r * 0.62f, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void heart(Canvas c, float x, float y, float s, boolean filled) {
        int col = filled ? RED : a(GRAY, 80);
        if (filled) circle(c, x + 6 * s, y + 6 * s, 9 * s, a(RED, 50));
        circle(c, x + 4 * s, y + 4 * s, 4.2f * s, col);
        circle(c, x + 9 * s, y + 4 * s, 4.2f * s, col);
        poly(c, col, x - 0.3f * s, y + 5.4f * s, x + 13.3f * s, y + 5.4f * s, x + 6.5f * s, y + 13f * s);
    }

    private void chevron(Canvas c, float cx, float cy, int dir, float h, int col, float w) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(col);
        path.reset();
        path.moveTo(cx - dir * h * 0.5f, cy - h);
        path.lineTo(cx + dir * h * 0.5f, cy);
        path.lineTo(cx - dir * h * 0.5f, cy + h);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void circleButton(Canvas c, float cx, float cy, float r, boolean on) {
        circle(c, cx, cy, r, on ? a(CYAN, 150) : 0xB0101834);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setColor(on ? 0xFF9FF3FF : a(CYAN, 190));
        c.drawCircle(cx, cy, r - 1f, p);
        p.setStyle(Paint.Style.FILL);
    }

    // =====================================================================
    //                              مدخل الرسم
    // =====================================================================
    public void draw(Canvas c, Game g, Ui ui) {
        vw = ui.vw;
        switch (g.state) {
            case MENU:
                drawMenu(c, g, ui);
                break;
            case GARAGE:
                drawGarage(c, g, ui);
                break;
            case SETTINGS:
                drawSettings(c, g, ui);
                break;
            case PLAY:
            case PAUSE:
                drawPlaySceneAndHud(c, g, ui);
                if (g.state == Game.State.PAUSE) drawPause(c, g, ui);
                break;
            case OVER:
                drawPlaySceneAndHud(c, g, ui);
                drawOver(c, g, ui);
                break;
        }
        if (g.toastTimer > 0 && g.toast.length() > 0) drawToast(c, g);
    }

    private void drawPlaySceneAndHud(Canvas c, Game g, Ui ui) {
        int ox = 0, oy = 0;
        if (g.shakeTimer > 0) {
            int m = (int) (g.shakeTimer * 12f) + 1;
            ox = rnd.nextInt(2 * m + 1) - m;
            oy = rnd.nextInt(2 * m + 1) - m;
        }
        c.save();
        c.translate(ox, oy);
        scene(c, g, g.scrollZ, g.px, g.profile.selected, true);
        c.restore();

        if (g.turbo && g.profile.quality == 1) speedLines(c);
        vignette(c);
        if (g.shakeTimer > 0) rect(c, 0, 0, vw, VH, a(0xFFFF2030, Math.min(70, (int) (g.shakeTimer * 180f))));

        if (g.state == Game.State.PLAY || g.state == Game.State.PAUSE) {
            drawHud(c, g, ui);
            drawControls(c, g, ui);
        } else {
            drawHud(c, g, ui);
        }
    }

    // =====================================================================
    //                         المشهد ثلاثي الأبعاد
    // =====================================================================
    private void strip(Canvas c, float x0, float x1, float z0, float z1, int col) {
        float s0 = S(z0), s1 = S(z1);
        poly(c, col, X(x0, s0), Y(s0), X(x1, s0), Y(s0), X(x1, s1), Y(s1), X(x0, s1), Y(s1));
    }

    private void scene(Canvas c, Game g, float scroll, float playerX, int carIdx, boolean live) {
        camX = (playerX - Game.ROAD_W * 0.5f) * 0.55f;
        final float cx0 = vw * 0.5f;

        // ---- السماء ----
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, 0, 0, YH, new int[]{0xFF060824, 0xFF2B1470, 0xFFFF5F8A},
                new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, vw, YH + 1, p);
        p.setShader(null);

        // نجوم صغيرة
        for (int i = 0; i < 26; i++) {
            float sx = (i * 97.3f) % vw;
            float sy = (i * 41.7f) % (YH - 40f);
            circle(c, sx, sy, 0.8f + (i % 3) * 0.35f, a(WHITE, 90 + (i % 4) * 30));
        }

        // ---- الشمس ----
        c.save();
        c.clipRect(0, 0, vw, YH);
        float sunX = cx0 + 96f - camX * 0.2f, sunY = YH - 8f;
        circle(c, sunX, sunY, 62f, a(0xFFFF4D8D, 40));
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, sunY - 46, 0, sunY + 46, 0xFFFFE066, 0xFFFF3D81, Shader.TileMode.CLAMP));
        c.drawCircle(sunX, sunY, 46f, p);
        p.setShader(null);
        for (int i = 0; i < 4; i++) {
            float by = sunY + 4 + i * 8;
            rect(c, sunX - 50, by, sunX + 50, by + 1.5f + i * 0.9f, 0xFFE0407A);
        }
        c.restore();

        // ---- أفق المدينة (Skyline) ----
        float off = (vw * 0.5f - 480f) - camX * 0.12f;
        for (int rep = -1; rep <= 1; rep++) {
            for (int i = 0; i < bN; i++) {
                float x = bX[i] + rep * 960f + off;
                if (x + bW[i] < 0 || x > vw) continue;
                float h = bH[i];
                rectGrad(c, x, YH - h, x + bW[i], YH + 1, 0xFF1A1048, 0xFF0C0830);
                rect(c, x, YH - h, x + bW[i], YH - h + 1.2f, a(MAG, 90));
                int cols = (int) (bW[i] / 6f), rows = (int) (h / 9f);
                for (int rr = 0; rr < rows; rr++) {
                    for (int cc = 0; cc < cols; cc++) {
                        int hsh = (i * 31 + rr * 7 + cc * 13) % 7;
                        if (hsh == 0) rect(c, x + 2 + cc * 6, YH - h + 4 + rr * 9, x + 4.5f + cc * 6, YH - h + 7.5f + rr * 9, a(0xFFFFE9A8, 200));
                        else if (hsh == 1) rect(c, x + 2 + cc * 6, YH - h + 4 + rr * 9, x + 4.5f + cc * 6, YH - h + 7.5f + rr * 9, a(CYAN, 170));
                    }
                }
            }
        }

        // ---- الأرض ----
        rectGrad(c, 0, YH, vw, VH, 0xFF1D0F44, 0xFF090620);

        // شبكة Synthwave على الأرض
        for (int k = 0; k < 16; k++) {
            float z = k * 70f - (scroll % 70f) + 35f;
            if (z < -40f || z > 1000f) continue;
            float s = S(z);
            float al = Math.min(1f, s * 2.2f);
            line(c, 0, Y(s), vw, Y(s), a(MAG, (int) (75 * al)), 0.6f + s * 0.8f);
        }
        float sF = S(1100f), sN = S(-60f);
        for (int i = -14; i <= 14; i++) {
            float wx = Game.ROAD_W * 0.5f + i * 80f;
            line(c, X(wx, sF), Y(sF), X(wx, sN), Y(sN), a(CYAN, 34), 0.8f);
        }

        // ---- الطريق ----
        polyGrad(c, YH, VH, 0xFF4A4378, 0xFF12121B,
                X(0, sF), Y(sF), X(Game.ROAD_W, sF), Y(sF), X(Game.ROAD_W, sN), Y(sN), X(0, sN), Y(sN));
        // بريق خفيف في نص الطريق
        strip(c, Game.ROAD_W * 0.5f - 60f, Game.ROAD_W * 0.5f + 60f, -60f, 1100f, a(WHITE, 8));

        // حواف نيون
        strip(c, -14f, 0f, -60f, 1100f, a(MAG, 60));
        strip(c, -4f, 0f, -60f, 1100f, MAG);
        strip(c, Game.ROAD_W, Game.ROAD_W + 14f, -60f, 1100f, a(CYAN, 60));
        strip(c, Game.ROAD_W, Game.ROAD_W + 4f, -60f, 1100f, CYAN);
        strip(c, 3f, 5f, -60f, 1100f, a(WHITE, 190));
        strip(c, Game.ROAD_W - 5f, Game.ROAD_W - 3f, -60f, 1100f, a(WHITE, 190));

        // خطوط الحارات
        float dOff = scroll % 44f;
        for (int k = -1; k < 25; k++) {
            float z0 = k * 44f - dOff, z1 = z0 + 22f;
            if (z1 < -60f || z0 > 1100f) continue;
            float s = S(Math.max(z0, -60f));
            int al = (int) (120 + 135 * Math.min(1f, s * 1.3f));
            for (int i = 1; i < Game.LANES; i++) {
                float xl = i * Game.LANE_W;
                strip(c, xl - 1.2f, xl + 1.2f, Math.max(z0, -60f), z1, a(0xFFE8ECFF, al));
            }
        }

        // أعمدة الإنارة
        for (int k = 9; k >= -1; k--) {
            float z = k * 120f - (scroll % 120f);
            if (z > 1000f || z < -30f) continue;
            pole(c, -40f, z, 1);
            pole(c, Game.ROAD_W + 40f, z, -1);
        }

        // ---- العربيات والحاجات ----
        int n = 0;
        if (live) {
            for (int i = 0; i < Game.MAX_OBJS; i++) {
                Game.Obj o = g.objs[i];
                if (!o.active) continue;
                order[n] = i;
                ozr[n] = o.type <= Game.T_TRUCK ? o.z - o.l * 0.5f : o.z;
                n++;
            }
        }
        boolean showPlayer = !live || (!g.dying && (g.invTimer <= 0 || ((int) (g.invTimer * 12f) % 2 == 0)));
        if (showPlayer) {
            order[n] = -1;
            ozr[n] = Game.PLAYER_L * -0.5f;
            n++;
        }
        for (int i = 1; i < n; i++) {         // ترتيب من البعيد للقريب
            int oi = order[i];
            float oz = ozr[i];
            int j = i - 1;
            while (j >= 0 && ozr[j] < oz) {
                order[j + 1] = order[j];
                ozr[j + 1] = ozr[j];
                j--;
            }
            order[j + 1] = oi;
            ozr[j + 1] = oz;
        }
        for (int i = 0; i < n; i++) {
            float zr = ozr[i];
            float s = S(zr);
            if (s <= 0.05f) continue;
            float sx = X(order[i] < 0 ? playerX : g.objs[order[i]].x, s);
            float sy = Y(s);
            if (order[i] < 0) {
                playerCar(c, g, carIdx, sx, sy, s, live);
            } else {
                Game.Obj o = g.objs[order[i]];
                switch (o.type) {
                    case Game.T_CAR:
                        carRear(c, sx, sy, s, o.color, 0, o.style, 0, false);
                        break;
                    case Game.T_TRUCK:
                        truckRear(c, sx, sy, s, o.color);
                        break;
                    case Game.T_COIN:
                        coin(c, sx, sy, s, o.spin);
                        break;
                    default:
                        nitroCan(c, sx, sy, s);
                        break;
                }
            }
        }

        // جزيئات (انفجار/شرر)
        if (live) {
            for (int i = 0; i < Game.MAX_PARTS; i++) {
                Game.Particle pt = g.parts[i];
                if (pt.life <= 0) continue;
                float s = S(pt.z);
                if (s <= 0.05f) continue;
                float px = X(pt.x, s), py = Y(s) - pt.h * XS * s;
                float al = Math.max(0f, pt.life / pt.maxLife);
                float rad = pt.size * XS * s * 1.6f;
                circle(c, px, py, rad * 2f, a(pt.color, (int) (60 * al)));
                circle(c, px, py, rad, a(pt.color, (int) (255 * al)));
            }
        }

        // ضباب الأفق (بيدمج العربيات البعيدة في الخلفية)
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, YH - 12, 0, YH + 70, new int[]{0x00FF5F8A, 0x88B03A9A, 0x00281060},
                new float[]{0f, 0.25f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, YH - 12, vw, YH + 70, p);
        p.setShader(null);
    }

    private void pole(Canvas c, float wx, float z, int dirToRoad) {
        float s = S(z);
        float x = X(wx, s), y = Y(s);
        float k = XS * s;
        float h = 66f * k;
        rect(c, x - 1.5f * k, y - h, x + 1.5f * k, y, 0xFF3A3470);
        float ax = x + dirToRoad * 13f * k;
        rect(c, Math.min(x, ax), y - h - 0.8f * k, Math.max(x, ax), y - h + 1.4f * k, 0xFF3A3470);
        circle(c, ax, y - h + 2f * k, 9f * k, a(0xFFFFE9A8, 45));
        circle(c, ax, y - h + 2f * k, 4.5f * k, a(0xFFFFE9A8, 110));
        circle(c, ax, y - h + 2f * k, 2.2f * k, 0xFFFFF4C8);
        // انعكاس على الأرض
        oval(c, ax - 12f * k, y - 2f * k, ax + 12f * k, y + 2f * k, a(0xFFFFE9A8, 26));
    }

    // =====================================================================
    //                         سبرايتات الخلف (Rear view)
    // =====================================================================
    private void playerCar(Canvas c, Game g, int car, float sx, float sy, float s, boolean live) {
        Cars.Model m = Cars.MODELS[car];
        int glow = car >= 10 ? m.accent : 0;
        boolean turbo = live && g.turbo;
        if (turbo) glow = ORANGE;
        carRear(c, sx, sy, s, m.body, m.accent, m.style, glow, true);
        if (turbo) {
            float k = XS * s * 1.2f;
            c.save();
            c.translate(sx, sy);
            c.scale(k, k);
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                float fx = sgn * (15f + m.style * 0.75f - 8f);
                float len = 9f + rnd.nextInt(9);
                poly(c, a(ORANGE, 230), fx - 3.2f, -5f, fx + 3.2f, -5f, fx, -5f + len);
                poly(c, a(0xFFFFE680, 255), fx - 1.6f, -5f, fx + 1.6f, -5f, fx, -5f + len * 0.55f);
                circle(c, fx, -5f, 5.5f, a(ORANGE, 90));
            }
            c.restore();
        }
    }

    /** عربية من الخلف. الأصل (0,0) = نص الأرض تحت العربية، والوحدات = وحدات العالم. */
    private void carRear(Canvas c, float sx, float sy, float s, int body, int accent, int style, int glow, boolean player) {
        float k = XS * s * 1.2f;
        c.save();
        c.translate(sx, sy);
        c.scale(k, k);
        float w = 15f + style * 0.75f;
        float ct = 36f - style * 1.5f;

        oval(c, -w - 5, -4, w + 5, 4, 0x70000000);
        if (glow != 0) {
            oval(c, -w - 8, -8, w + 8, 4, a(glow, 70));
            oval(c, -w - 2, -4.5f, w + 2, 2f, a(glow, 190));
        }
        // العجل
        rrect(c, -w - 2f, -13, -w + 5, 0, 2, 0xFF0C0C10);
        rrect(c, w - 5, -13, w + 2f, 0, 2, 0xFF0C0C10);
        // الصدّام السفلي
        rrectGrad(c, -w, -13, w, -3.5f, 3, lighten(body, 85), lighten(body, 52));
        // الكابينة (الزجاج الخلفي)
        polyGrad(c, -ct, -20, 0xFF3C5F96, 0xFF14213F, -w + 4, -20, w - 4, -20, w - 8, -ct, -w + 8, -ct);
        poly(c, a(WHITE, 38), -w + 9, -ct + 1.5f, -w + 15, -ct + 1.5f, -w + 11, -21.5f, -w + 6, -21.5f);
        rect(c, -w + 8, -ct - 0.4f, w - 8, -ct + 2f, lighten(body, 95));
        // الشنطة
        rrectGrad(c, -w, -20.5f, w, -8.5f, 4, lighten(body, 128), body);
        // لمعة أعلى الشنطة
        rect(c, -w + 4, -20f, w - 4, -18.8f, a(WHITE, 70));
        // خط السباق
        if (accent != 0) rect(c, -1.8f, -20f, 1.8f, -9f, a(accent, 215));
        // الأنوار الخلفية
        circle(c, -w + 5.5f, -15.2f, 5.6f, a(RED, 48));
        circle(c, w - 5.5f, -15.2f, 5.6f, a(RED, 48));
        rrect(c, -w + 1.8f, -17.6f, -w + 9.4f, -13f, 1.6f, 0xFFFF2D3A);
        rrect(c, w - 9.4f, -17.6f, w - 1.8f, -13f, 1.6f, 0xFFFF2D3A);
        rect(c, -w + 2.6f, -16.4f, -w + 8.4f, -15.4f, 0xFFFFB0B0);
        rect(c, w - 8.4f, -16.4f, w - 2.6f, -15.4f, 0xFFFFB0B0);
        // اللوحة
        rrect(c, -4.8f, -13.2f, 4.8f, -8.6f, 0.8f, 0xFFEDEFF5);
        rect(c, -3.2f, -11.6f, 3.2f, -10.4f, 0xFF3A4668);
        // جناح خلفي
        if (style >= 3) {
            rect(c, -w + 5, -22.5f, -w + 7.5f, -19.5f, 0xFF15151C);
            rect(c, w - 7.5f, -22.5f, w - 5, -19.5f, 0xFF15151C);
            float ex = style == 4 ? 1.5f : 0f;
            rrect(c, -w - 0.5f - ex, -25.2f, w + 0.5f + ex, -22.2f, 1.2f, style == 4 && accent != 0 ? accent : 0xFF1A1A22);
            rect(c, -w - 0.5f - ex, -25.2f, w + 0.5f + ex, -24.3f, a(WHITE, 80));
        }
        // عوادم
        circle(c, -w + 7f, -5.6f, 2.3f, 0xFF8D95A3);
        circle(c, -w + 7f, -5.6f, 1.2f, 0xFF1A1A20);
        circle(c, w - 7f, -5.6f, 2.3f, 0xFF8D95A3);
        circle(c, w - 7f, -5.6f, 1.2f, 0xFF1A1A20);
        c.restore();
    }

    private void truckRear(Canvas c, float sx, float sy, float s, int cab) {
        float k = XS * s * 1.1f;
        c.save();
        c.translate(sx, sy);
        c.scale(k, k);
        oval(c, -27, -5, 27, 5, 0x70000000);
        rrect(c, -21.5f, -13, -14, 0, 2, 0xFF0C0C10);
        rrect(c, 14, -13, 21.5f, 0, 2, 0xFF0C0C10);
        rect(c, -19, -10, 19, -4, 0xFF2A2D35);
        rrectGrad(c, -19, -47, 19, -9, 2.5f, 0xFFE9EDF5, 0xFFA9B1C2);
        rect(c, -19, -47, 19, -44.6f, a(WHITE, 120));
        rect(c, -0.6f, -45, 0.6f, -11, a(0xFF3A4260, 120));
        rect(c, -19, -37, 19, -36.4f, a(0xFF3A4260, 90));
        rect(c, -19, -27, 19, -26.4f, a(0xFF3A4260, 90));
        rect(c, -19, -33, 19, -29, a(cab, 230));
        circle(c, -15f, -11.5f, 7f, a(RED, 50));
        circle(c, 15f, -11.5f, 7f, a(RED, 50));
        rrect(c, -18, -13.8f, -11.5f, -9.5f, 1.4f, 0xFFFF2D3A);
        rrect(c, 11.5f, -13.8f, 18, -9.5f, 1.4f, 0xFFFF2D3A);
        rect(c, -6, -9.5f, 6, -7.5f, 0xFFD9DCE4);
        c.restore();
    }

    private void coin(Canvas c, float sx, float sy, float s, float spin) {
        float k = XS * s * 1.3f;
        c.save();
        c.translate(sx, sy);
        c.scale(k, k);
        oval(c, -9, -2.5f, 9, 2.5f, 0x55000000);
        float t = (System.currentTimeMillis() / 1000f) * 4.2f + spin;
        float w = 2.2f + 7.2f * Math.abs((float) Math.cos(t));
        float cy = -15f + (float) Math.sin(t * 0.7f) * 1.2f;
        circle(c, 0, cy, 13f, a(GOLD, 45));
        circle(c, 0, cy, 9.5f, a(GOLD, 80));
        rrectGrad(c, -w, cy - 8f, w, cy + 8f, Math.min(w, 8f), 0xFFFFF2A8, 0xFFE0A100);
        if (w > 4.5f) strokeRR(c, -w + 1.8f, cy - 6.2f, w - 1.8f, cy + 6.2f, Math.min(w - 1.8f, 6f), a(0xFFA86A00, 200), 0.9f);
        c.restore();
    }

    private void nitroCan(Canvas c, float sx, float sy, float s) {
        float k = XS * s * 1.3f;
        c.save();
        c.translate(sx, sy);
        c.scale(k, k);
        oval(c, -9, -2.5f, 9, 2.5f, 0x55000000);
        circle(c, 0, -13f, 15f, a(GREEN, 50));
        circle(c, 0, -13f, 10.5f, a(GREEN, 80));
        rrectGrad(c, -6.5f, -24f, 6.5f, -3f, 3.5f, 0xFF7DFFB8, 0xFF16A35E);
        rect(c, -4f, -27f, 4f, -24f, 0xFFD9DCE4);
        strokeRR(c, -6f, -23.5f, 6f, -3.5f, 3.2f, a(WHITE, 200), 0.8f);
        text(c, "N", 0, -9f, 11f, WHITE, 1, tfBold);
        c.restore();
    }

    // =====================================================================
    //                        تأثيرات فوق المشهد
    // =====================================================================
    private void speedLines(Canvas c) {
        float cx = vw * 0.5f, cy = YH + 34f;
        for (int i = 0; i < 12; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            float r0 = 110f + rnd.nextInt(150);
            float r1 = r0 + 30f + rnd.nextInt(60);
            float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
            line(c, cx + ca * r0 * 1.5f, cy + sa * r0, cx + ca * r1 * 1.5f, cy + sa * r1, a(WHITE, 40 + rnd.nextInt(50)), 1.1f);
        }
    }

    private void vignette(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, 0, vw * 0.22f, 0, 0x88050616, 0x00050616, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, vw * 0.22f, VH, p);
        p.setShader(new LinearGradient(vw * 0.78f, 0, vw, 0, 0x00050616, 0x88050616, Shader.TileMode.CLAMP));
        c.drawRect(vw * 0.78f, 0, vw, VH, p);
        p.setShader(null);
    }

    // =====================================================================
    //                           HUD + أزرار اللعب
    // =====================================================================
    private void drawHud(Canvas c, Game g, Ui ui) {
        // كارت السكور
        glass(c, 14, 12, 150, 70, 12, CYAN);
        text(c, "SCORE", 28, 30, 10, GRAY, 0, tfReg);
        text(c, String.valueOf(Math.min(g.currentScore(), 999999)), 28, 60, 26, WHITE, 0, tfBold);

        // القلوب
        for (int i = 0; i < g.maxLives; i++) heart(c, 16 + i * 21f, 80, 1.15f, i < g.lives);

        // العملات
        glass(c, 14, 102, 130, 128, 13, 0);
        coinIcon(c, 29, 115, 7f);
        text(c, String.valueOf(g.profile.coins), 42, 120, 13, GOLD, 0, tfBold);
        if (g.runCoins > 0) text(c, "+" + g.runCoins, 124, 120, 10, GREEN, 2, tfBold);

        // كارت السرعة
        float sw = 118f, sxx = ui.vw - 14f - sw;
        glass(c, sxx, 62, sxx + sw, 120, 12, ORANGE);
        text(c, "KM/H", sxx + 14, 80, 10, GRAY, 0, tfReg);
        text(c, String.valueOf((int) (g.vCur * 0.5f)), sxx + 14, 110, 26, g.turbo ? ORANGE : WHITE, 0, tfBold);

        // المستوى
        glass(c, ui.vw - 14f - 88f, 126, ui.vw - 14f, 150, 12, 0);
        text(c, "LEVEL " + g.level, ui.vw - 14f - 44f, 143, 11, CYAN, 1, tfBold);

        // رسائل وسط الشاشة
        if (g.bannerTimer > 0 && ((int) (g.bannerTimer * 6f) % 2 == 0)) {
            textGrad(c, g.bannerText, vw * 0.5f, 74, 30, 0xFFFFE066, 0xFFFF6A3D, 1, tfItalic);
        }
        if (g.nearTimer > 0) {
            text(c, "NEAR MISS  +5", vw * 0.5f, 104, 15, GREEN, 1, tfBold);
        }
    }

    private void drawControls(Canvas c, Game g, Ui ui) {
        pad(c, ui.ctlLeft, g.inLeft, -1);
        pad(c, ui.ctlRight, g.inRight, 1);

        // زرار التيربو + حلقة النيترو
        float cx = ui.turboCx, cy = ui.turboCy, r = ui.turboR;
        boolean on = g.inTurbo;
        if (g.turbo) circle(c, cx, cy, r + 14, a(ORANGE, 60));
        circle(c, cx, cy, r + 8, 0x80101834);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5.5f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(a(WHITE, 40));
        c.drawCircle(cx, cy, r + 3f, p);
        rf.set(cx - r - 3f, cy - r - 3f, cx + r + 3f, cy + r + 3f);
        p.setColor(g.nitroLocked ? RED : CYAN);
        c.drawArc(rf, -90f, 360f * g.nitro / 100f, false, p);
        p.setStyle(Paint.Style.FILL);

        float rr = on ? r - 4f : r - 1f;
        p.setColor(WHITE);
        p.setShader(new LinearGradient(0, cy - rr, 0, cy + rr, 0xFFFFA52E, 0xFFFF3D3D, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, rr, p);
        p.setShader(null);
        circle(c, cx, cy - rr * 0.45f, rr * 0.6f, a(WHITE, 36));
        // علامة الصاعقة
        float b = rr / 46f;
        poly(c, WHITE, cx + 3 * b, cy - 21 * b, cx - 13 * b, cy + 3 * b, cx - 2 * b, cy + 3 * b,
                cx - 6 * b, cy + 22 * b, cx + 13 * b, cy - 5 * b, cx + 2 * b, cy - 5 * b);

        // Pause
        RectF pr = ui.ctlPause;
        circleButton(c, pr.centerX(), pr.centerY(), pr.width() * 0.5f, false);
        if (g.state == Game.State.PAUSE) {
            poly(c, WHITE, pr.centerX() - 5, pr.centerY() - 9, pr.centerX() - 5, pr.centerY() + 9, pr.centerX() + 9, pr.centerY());
        } else {
            rrect(c, pr.centerX() - 7, pr.centerY() - 8, pr.centerX() - 2.5f, pr.centerY() + 8, 1.5f, WHITE);
            rrect(c, pr.centerX() + 2.5f, pr.centerY() - 8, pr.centerX() + 7, pr.centerY() + 8, 1.5f, WHITE);
        }
    }

    private void pad(Canvas c, RectF r, boolean on, int dir) {
        float rad = 20f;
        rrect(c, r.left, r.top, r.right, r.bottom, rad, on ? a(CYAN, 140) : 0xB0101834);
        strokeRR(c, r.left + 1, r.top + 1, r.right - 1, r.bottom - 1, rad, on ? 0xFF9FF3FF : a(CYAN, 200), 2f);
        rrect(c, r.left + 3, r.top + 3, r.right - 3, r.centerY(), rad - 3, a(WHITE, on ? 40 : 18));
        float cx = r.centerX(), cy = r.centerY();
        chevron(c, cx - dir * 7f, cy, dir, 10f, a(WHITE, on ? 255 : 150), 4.2f);
        chevron(c, cx + dir * 6f, cy, dir, 10f, WHITE, 4.2f);
    }

    // =====================================================================
    //                              القائمة الرئيسية
    // =====================================================================
    private void drawMenu(Canvas c, Game g, Ui ui) {
        float sway = (float) Math.sin(g.menuT * 0.9f);
        float showX = Game.ROAD_W * 0.5f + sway * 20f;
        scene(c, g, g.menuT * 150f, showX, g.profile.selected, false);
        vignette(c);

        // تعتيم جهة الأزرار
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        p.setShader(new LinearGradient(vw * 0.38f, 0, vw * 0.7f, 0, 0x00060818, 0xE0060818, Shader.TileMode.CLAMP));
        c.drawRect(vw * 0.38f, 0, vw, VH, p);
        p.setShader(null);

        // العنوان
        float bx = ui.menu[0].left;
        float ts = Math.min(36f, (bx - 44f) / 6.6f);
        textGrad(c, "RASHADOOZ", 26, 78, ts, WHITE, CYAN, 0, tfItalic);
        textGrad(c, "RACE", 24, 78 + ts * 1.5f, ts * 1.75f, 0xFFFFD25A, 0xFFFF2D95, 0, tfItalic);
        float uy = 78 + ts * 1.5f + 12f;
        rrectGrad(c, 26, uy, 26 + 150, uy + 4, 2, MAG, CYAN);
        text(c, "ULTIMATE STREET RACING", 27, uy + 22, 11, GRAY, 0, tfBold);

        // العملات + أفضل نتيجة
        float cw = 128f;
        glass(c, vw - 14f - cw, 16, vw - 14f, 44, 14, 0);
        coinIcon(c, vw - 14f - cw + 16, 30, 7.5f);
        text(c, String.valueOf(g.profile.coins), vw - 14f - 12f, 35.5f, 14, GOLD, 2, tfBold);

        // بيانات السيارة المختارة
        int sel = g.profile.selected;
        Cars.Stats st = Cars.stats(sel, g.profile.lv[sel]);
        glass(c, 24, 290, 24 + 190, 346, 12, Cars.tierColor(sel));
        text(c, Cars.MODELS[sel].name, 40, 312, 15, WHITE, 0, tfBold);
        text(c, st.hp + " HP  |  " + Cars.tier(sel), 40, 330, 10.5f, GRAY, 0, tfReg);
        text(c, "BEST " + g.profile.best, 24 + 190 - 12, 330, 10.5f, GOLD, 2, tfBold);

        // الأزرار
        String[] labels = {"START", "GARAGE", "SETTINGS", "QUIT", "DEVELOPER ACCOUNT"};
        int[] kinds = {0, 1, 1, 2, 1};
        float[] sizes = {17f, 14f, 14f, 14f, 11.5f};
        for (int i = 0; i < 5; i++) button(c, ui.menu[i], labels[i], kinds[i], sizes[i]);
    }

    // =====================================================================
    //                                 الجراج
    // =====================================================================
    private void header(Canvas c, Ui ui, String title, Game g, boolean coins) {
        circleButton(c, ui.gBack.centerX(), ui.gBack.centerY(), 20f, false);
        chevron(c, ui.gBack.centerX() - 2, ui.gBack.centerY(), -1, 8f, WHITE, 3.4f);
        text(c, title, 72, 44, 23, WHITE, 0, tfItalic);
        if (coins) {
            float cw = 128f;
            glass(c, vw - 14f - cw, 18, vw - 14f, 46, 14, 0);
            coinIcon(c, vw - 14f - cw + 16, 32, 7.5f);
            text(c, String.valueOf(g.profile.coins), vw - 14f - 12f, 37.5f, 14, GOLD, 2, tfBold);
        }
    }

    private void drawBackdrop(Canvas c, Game g) {
        scene(c, g, g.menuT * 90f, Game.ROAD_W * 0.5f + (float) Math.sin(g.menuT * 0.5f) * 30f, g.profile.selected, false);
        rectGrad(c, 0, 0, vw, VH, 0xE60A0D2A, 0xF2080A1E);
    }

    private void statBar(Canvas c, float x0, float x1, float y, String label, float v, int col) {
        text(c, label, x0, y + 8.5f, 10, GRAY, 0, tfBold);
        float bl = x0 + 66f;
        rrect(c, bl, y, x1, y + 9, 4.5f, a(WHITE, 28));
        float fw = Math.max(9f, (x1 - bl) * v);
        rrectGrad(c, bl, y, bl + fw, y + 9, 4.5f, lighten(col, 125), col);
    }

    private void drawGarage(Canvas c, Game g, Ui ui) {
        drawBackdrop(c, g);
        header(c, ui, "GARAGE", g, true);

        int car = g.gCar;
        Cars.Model m = Cars.MODELS[car];
        boolean owned = g.profile.owned[car];
        int[] lv = g.profile.lv[car];
        Cars.Stats st = Cars.stats(car, lv);
        float cx = ui.garageCx;

        // معلومات السيارة
        text(c, "CAR " + (car + 1 < 10 ? "0" : "") + (car + 1) + " / 16", cx, 76, 10.5f, GRAY, 1, tfBold);
        text(c, m.name, cx, 102, 24, WHITE, 1, tfItalic);
        int tcol = Cars.tierColor(car);
        text(c, Cars.tier(car) + "   |   " + st.hp + " HP", cx, 122, 11.5f, tcol, 1, tfBold);

        // منصة العرض
        float py = 246f;
        oval(c, cx - 112, py - 4, cx + 112, py + 24, a(CYAN, 26));
        oval(c, cx - 92, py, cx + 92, py + 20, a(CYAN, 40));
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        p.setColor(a(CYAN, 170));
        rf.set(cx - 92, py, cx + 92, py + 20);
        c.drawOval(rf, p);
        p.setColor(a(MAG, 150));
        rf.set(cx - 112, py - 4, cx + 112, py + 24);
        c.drawOval(rf, p);
        p.setStyle(Paint.Style.FILL);
        // سيارة العرض (كبيرة) مع أنيميشن خفيف
        float bob = (float) Math.sin(g.menuT * 2f) * 1.2f;
        carRear(c, cx, py + 14 + bob, 2.5f, m.body, m.accent, m.style, car >= 10 ? m.accent : 0, true);
        if (!owned) {
            rrect(c, cx - 74, py - 118, cx + 74, py + 18, 24, 0x66070918);
            // قفل
            rrect(c, cx - 14, py - 56, cx + 14, py - 32, 5, GOLD);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4f);
            p.setColor(GOLD);
            rf.set(cx - 9, py - 74, cx + 9, py - 50);
            c.drawArc(rf, 180f, 180f, false, p);
            p.setStyle(Paint.Style.FILL);
            circle(c, cx, py - 46, 3f, 0xFF2A1408);
        }

        // الأسهم
        circleButton(c, ui.gPrev.centerX(), ui.gPrev.centerY(), 20f, false);
        chevron(c, ui.gPrev.centerX() - 2, ui.gPrev.centerY(), -1, 8f, WHITE, 3.4f);
        circleButton(c, ui.gNext.centerX(), ui.gNext.centerY(), 20f, false);
        chevron(c, ui.gNext.centerX() + 2, ui.gNext.centerY(), 1, 8f, WHITE, 3.4f);

        // الإحصائيات
        float x0 = 24f, x1 = ui.garagePx - 22f;
        statBar(c, x0, x1, 284, "SPEED", st.barSpeed, CYAN);
        statBar(c, x0, x1, 300, "ACCEL", st.barAccel, GREEN);
        statBar(c, x0, x1, 316, "HANDLING", st.barHandling, 0xFFA97BFF);
        statBar(c, x0, x1, 332, "NITRO", st.barNitro, ORANGE);

        // لوحة التطويرات
        float px0 = ui.garagePx;
        text(c, "UPGRADES", px0 + 2, 58, 11, GRAY, 0, tfBold);
        for (int i = 0; i < Cars.PARTS; i++) {
            RectF row = ui.gRow[i];
            glass(c, row.left, row.top, row.right, row.bottom, 12, owned ? CYAN : a(GRAY, 120));
            text(c, Cars.PART_NAMES[i], row.left + 14, row.top + 17, 12, WHITE, 0, tfBold);
            for (int j = 0; j < Cars.MAX_LVL; j++) {
                float bxp = row.left + 14 + j * 19f;
                int col = j < lv[i] ? (j == Cars.MAX_LVL - 1 ? GOLD : CYAN) : a(WHITE, 36);
                rrect(c, bxp, row.top + 25, bxp + 16, row.top + 31, 3, col);
            }
            RectF b = ui.gUp[i];
            int lvl = lv[i];
            if (lvl >= Cars.MAX_LVL) {
                rrect(c, b.left, b.top, b.right, b.bottom, 15, a(GOLD, 40));
                strokeRR(c, b.left + 1, b.top + 1, b.right - 1, b.bottom - 1, 15, GOLD, 1.5f);
                text(c, "MAX", b.centerX(), b.centerY() + 4.5f, 12.5f, GOLD, 1, tfBold);
            } else {
                int cost = Cars.upgradeCost(car, i, lvl);
                boolean can = owned && g.profile.coins >= cost;
                button(c, b, null, can ? 3 : 4, 12);
                coinIcon(c, b.left + 17, b.centerY(), 6f);
                text(c, String.valueOf(cost), b.right - 11, b.centerY() + 4.5f, 12.5f, can ? 0xFF2A1408 : a(GRAY, 220), 2, tfBold);
            }
        }

        // زرار الشراء/الاختيار
        if (!owned) {
            int price = Cars.price(car);
            boolean can = g.profile.coins >= price;
            button(c, ui.gAction, null, can ? 3 : 4, 15);
            coinIcon(c, ui.gAction.centerX() - 46, ui.gAction.centerY(), 8f);
            text(c, "BUY  " + price, ui.gAction.centerX() - 30, ui.gAction.centerY() + 5.5f, 16, can ? 0xFF2A1408 : a(GRAY, 220), 0, tfBold);
        } else if (g.profile.selected == car) {
            button(c, ui.gAction, "SELECTED", 5, 15);
        } else {
            button(c, ui.gAction, "SELECT", 0, 15);
        }
    }

    // =====================================================================
    //                               الإعدادات
    // =====================================================================
    private void toggle(Canvas c, float rx, float cy, boolean on) {
        float w = 46f, h = 24f;
        rrect(c, rx - w, cy - h / 2, rx, cy + h / 2, h / 2, on ? a(GREEN, 230) : a(GRAY, 90));
        circle(c, on ? rx - h / 2 : rx - w + h / 2, cy, h / 2 - 3f, WHITE);
    }

    private void drawSettings(Canvas c, Game g, Ui ui) {
        drawBackdrop(c, g);
        header(c, ui, "SETTINGS", g, false);
        String[] names = {"Sound effects", "Engine sound", "Volume", "Vibration", "Graphics quality", "Reset progress"};
        for (int i = 0; i < Ui.SETTINGS_ROWS; i++) {
            RectF r = ui.sRow[i];
            glass(c, r.left, r.top, r.right, r.bottom, 13, i == 5 ? RED : CYAN);
            text(c, names[i], r.left + 18, r.centerY() + 5, 14, WHITE, 0, tfBold);
            float rx = r.right - 16, cy = r.centerY();
            switch (i) {
                case 0:
                    toggle(c, rx, cy, g.profile.sound);
                    break;
                case 1:
                    toggle(c, rx, cy, g.profile.engine);
                    break;
                case 2:
                    for (int j = 0; j < 4; j++) {
                        float bx = rx - (4 - j) * 14f + 3f;
                        float hh = 7f + j * 4f;
                        rrect(c, bx, cy + 9 - hh, bx + 9, cy + 9, 2, j <= g.profile.volume ? CYAN : a(WHITE, 40));
                    }
                    break;
                case 3:
                    toggle(c, rx, cy, g.profile.vibration);
                    break;
                case 4:
                    text(c, g.profile.quality == 1 ? "HIGH" : "LOW", rx, cy + 5, 13, g.profile.quality == 1 ? GREEN : ORANGE, 2, tfBold);
                    break;
                default:
                    text(c, g.resetArmed ? "TAP TO CONFIRM" : "ERASE", rx, cy + 5, 12.5f, RED, 2, tfBold);
                    break;
            }
        }
        text(c, "Rashadooz Race  v1.0   |   Developer: Omar (rashadooz)   |   github.com/omar-rashadooz", vw * 0.5f, 342, 10, GRAY, 1, tfReg);
    }

    // =====================================================================
    //                          Pause / نهاية الجولة
    // =====================================================================
    private void drawPause(Canvas c, Game g, Ui ui) {
        rect(c, 0, 0, vw, VH, 0x99050616);
        RectF r = ui.pauseCard;
        glass(c, r.left, r.top, r.right, r.bottom, 20, 0);
        rrectGrad(c, r.left + 40, r.top, r.right - 40, r.top + 3.5f, 1.7f, CYAN, MAG);
        textGrad(c, "PAUSED", r.centerX(), r.top + 52, 32, WHITE, CYAN, 1, tfItalic);
        button(c, ui.pause[0], "RESUME", 0, 15);
        button(c, ui.pause[1], "MAIN MENU", 1, 14);
    }

    private void drawOver(Canvas c, Game g, Ui ui) {
        rect(c, 0, 0, vw, VH, 0xB0050616);
        RectF r = ui.overCard;
        glass(c, r.left, r.top, r.right, r.bottom, 22, 0);
        rrectGrad(c, r.left + 40, r.top, r.right - 40, r.top + 3.5f, 1.7f, MAG, CYAN);
        textGrad(c, "CRASHED", r.centerX(), r.top + 50, 36, 0xFFFFD25A, 0xFFFF2D4E, 1, tfItalic);
        text(c, "SCORE", r.centerX(), r.top + 74, 10.5f, GRAY, 1, tfBold);
        text(c, String.valueOf(g.currentScore()), r.centerX(), r.top + 108, 38, WHITE, 1, tfBold);
        if (g.newBest) text(c, "NEW BEST!", r.centerX(), r.top + 128, 14, GOLD, 1, tfBold);
        else text(c, "BEST " + g.profile.best, r.centerX(), r.top + 128, 12, GRAY, 1, tfBold);

        float y = r.top + 156;
        text(c, "Distance " + (int) (g.dist / 20f) + " m", r.left + 24, y, 12, GRAY, 0, tfReg);
        text(c, "Cars passed " + g.passed + "   Near miss " + g.nearCount, r.right - 24, y, 12, GRAY, 2, tfReg);
        coinIcon(c, r.centerX() - 66, y + 28, 8f);
        text(c, "+" + (g.runCoins + g.overReward) + " coins earned", r.centerX() - 52, y + 33, 14, GOLD, 0, tfBold);

        button(c, ui.over[0], "RETRY", 0, 13);
        button(c, ui.over[1], "GARAGE", 1, 13);
        button(c, ui.over[2], "MENU", 1, 13);
    }

    private void drawToast(Canvas c, Game g) {
        float w = Math.max(160f, g.toast.length() * 7.4f + 40f);
        float x = vw * 0.5f - w / 2f, y = 318f;
        int al = (int) (255 * Math.min(1f, g.toastTimer * 2.5f));
        rrect(c, x, y, x + w, y + 30, 15, a(0xFF101834, Math.min(230, al)));
        strokeRR(c, x + 0.5f, y + 0.5f, x + w - 0.5f, y + 29.5f, 15, a(CYAN, Math.min(200, al)), 1.2f);
        text(c, g.toast, vw * 0.5f, y + 20, 13, a(WHITE, al), 1, tfBold);
    }
}
