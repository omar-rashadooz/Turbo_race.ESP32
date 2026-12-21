package com.rashadooz.carrace;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/**
 * - بيشغّل الـ game loop في Thread لوحده.
 * - بيكبّر الشاشة المنطقية 320x240 على شاشة الموبايل (من غير تشويه) مع أطراف سودا.
 * - بيرسم أزرار اللمس: LEFT / RIGHT / TURBO / PAUSE، وبيدعم Multi-touch.
 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private final Game game;
    private final Renderer renderer = new Renderer();
    private final SurfaceHolder holder;

    private Thread thread;
    private volatile boolean running;

    // تحويل الشاشة المنطقية لشاشة الجهاز
    private int sw = 1, sh = 1;
    private float scale = 1f, offX = 0f, offY = 0f;

    // مناطق الأزرار (بإحداثيات الشاشة الحقيقية)
    private final RectF btnLeft = new RectF();
    private final RectF btnRight = new RectF();
    private final RectF btnPause = new RectF();
    private float turboCx, turboCy, turboR;

    private final Paint ui = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final Path arrow = new Path();

    private boolean touchLeft, touchRight, touchTurbo;
    private boolean keyLeft, keyRight, keyTurbo;

    public GameView(Context ctx) {
        super(ctx);
        holder = getHolder();
        holder.addCallback(this);
        game = new Game(ctx);
        setFocusable(true);
    }

    // =====================================================================
    //                        دورة حياة الـ Thread
    // =====================================================================
    public void resume() {
        if (running) return;
        running = true;
        thread = new Thread(this, "GameLoop");
        thread.start();
    }

    public void pause() {
        game.pauseIfPlaying();
        running = false;
        if (thread != null) {
            try {
                thread.join(500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            thread = null;
        }
    }

    public void release() {
        game.release();
    }

    @Override
    public void surfaceCreated(SurfaceHolder h) {
    }

    @Override
    public void surfaceChanged(SurfaceHolder h, int format, int width, int height) {
        sw = Math.max(1, width);
        sh = Math.max(1, height);
        computeLayout();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder h) {
    }

    private void computeLayout() {
        scale = Math.min(sw / (float) Game.SCREEN_W, sh / (float) Game.SCREEN_H);
        offX = (sw - Game.SCREEN_W * scale) / 2f;
        offY = (sh - Game.SCREEN_H * scale) / 2f;

        float m = sh * 0.05f;
        float s = sh * 0.24f;
        float gap = s * 0.18f;
        btnLeft.set(m, sh - m - s, m + s, sh - m);
        btnRight.set(m + s + gap, sh - m - s, m + 2 * s + gap, sh - m);
        turboR = s * 0.62f;
        turboCx = sw - m - turboR;
        turboCy = sh - m - turboR;
        float ps = s * 0.5f;
        btnPause.set(sw - m - ps, m, sw - m, m + ps);
    }

    // =====================================================================
    //                              Game loop
    // =====================================================================
    @Override
    public void run() {
        long last = System.nanoTime();
        while (running) {
            long t0 = System.nanoTime();
            float dt = (t0 - last) / 1e9f;
            last = t0;
            if (dt > 0.05f) dt = 0.05f;

            if (holder.getSurface().isValid()) {
                game.update(dt);
                if (game.consumeHaptic()) {
                    post(new Runnable() {
                        @Override
                        public void run() {
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        }
                    });
                }
                Canvas c = null;
                try {
                    c = holder.lockCanvas();
                    if (c != null) drawFrame(c);
                } catch (Exception ignored) {
                    // السطح اتقفل فجأة، نكمل اللفة الجاية
                } finally {
                    if (c != null) {
                        try {
                            holder.unlockCanvasAndPost(c);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }

            long spent = (System.nanoTime() - t0) / 1_000_000L;
            long sleep = 16 - spent;
            if (sleep > 0) {
                try {
                    Thread.sleep(sleep);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    private void drawFrame(Canvas c) {
        c.drawColor(Color.BLACK);
        c.save();
        c.translate(offX, offY);
        c.scale(scale, scale);
        c.clipRect(0, 0, Game.SCREEN_W, Game.SCREEN_H);
        synchronized (game) {
            renderer.draw(c, game);
        }
        c.restore();
        drawControls(c);
    }

    // =====================================================================
    //                           أزرار اللمس (رسم)
    // =====================================================================
    private void drawControls(Canvas c) {
        Game.State st = game.getState();
        if (st != Game.State.PLAY && st != Game.State.PAUSE) return;

        ui.setStyle(Paint.Style.FILL);

        // LEFT / RIGHT
        drawPad(c, btnLeft, touchLeft || keyLeft);
        drawPad(c, btnRight, touchRight || keyRight);
        drawArrow(c, btnLeft, -1);
        drawArrow(c, btnRight, 1);

        // TURBO + حلقة النيترو
        boolean turboOn = touchTurbo || keyTurbo;
        ui.setStyle(Paint.Style.FILL);
        ui.setColor(turboOn ? 0xCCFF8C00 : 0x66FF8C00);
        c.drawCircle(turboCx, turboCy, turboR, ui);

        float nitro = game.getNitro();
        boolean locked = game.isNitroLocked();
        ui.setStyle(Paint.Style.STROKE);
        ui.setStrokeWidth(turboR * 0.12f);
        ui.setColor(locked ? 0xFFDC1E1E : 0xFF3CDCFF);
        tmp.set(turboCx - turboR, turboCy - turboR, turboCx + turboR, turboCy + turboR);
        c.drawArc(tmp, -90f, 360f * nitro / 100f, false, ui);

        ui.setStyle(Paint.Style.FILL);
        ui.setColor(Color.WHITE);
        ui.setTextAlign(Paint.Align.CENTER);
        ui.setFakeBoldText(true);
        ui.setTextSize(turboR * 0.34f);
        c.drawText("TURBO", turboCx, turboCy + turboR * 0.12f, ui);
        ui.setFakeBoldText(false);
        ui.setTextAlign(Paint.Align.LEFT);

        // PAUSE / RESUME
        ui.setColor(0x66FFFFFF);
        c.drawRoundRect(btnPause, 16f, 16f, ui);
        ui.setColor(Color.WHITE);
        float bw = btnPause.width();
        if (st == Game.State.PAUSE) {
            arrow.reset();
            arrow.moveTo(btnPause.left + bw * 0.35f, btnPause.top + bw * 0.25f);
            arrow.lineTo(btnPause.left + bw * 0.35f, btnPause.bottom - bw * 0.25f);
            arrow.lineTo(btnPause.right - bw * 0.25f, btnPause.centerY());
            arrow.close();
            c.drawPath(arrow, ui);
        } else {
            c.drawRect(btnPause.left + bw * 0.28f, btnPause.top + bw * 0.25f,
                    btnPause.left + bw * 0.44f, btnPause.bottom - bw * 0.25f, ui);
            c.drawRect(btnPause.left + bw * 0.56f, btnPause.top + bw * 0.25f,
                    btnPause.left + bw * 0.72f, btnPause.bottom - bw * 0.25f, ui);
        }
    }

    private void drawPad(Canvas c, RectF r, boolean active) {
        ui.setStyle(Paint.Style.FILL);
        ui.setColor(active ? 0xB4FFFFFF : 0x50FFFFFF);
        c.drawRoundRect(r, r.width() * 0.2f, r.width() * 0.2f, ui);
    }

    private void drawArrow(Canvas c, RectF r, int dir) {
        float cx = r.centerX(), cy = r.centerY(), s = r.width() * 0.22f;
        arrow.reset();
        arrow.moveTo(cx + dir * s, cy);
        arrow.lineTo(cx - dir * s, cy - s * 1.2f);
        arrow.lineTo(cx - dir * s, cy + s * 1.2f);
        arrow.close();
        ui.setStyle(Paint.Style.FILL);
        ui.setColor(0xE6101020);
        c.drawPath(arrow, ui);
    }

    // =====================================================================
    //                               اللمس
    // =====================================================================
    private static boolean hit(RectF r, float x, float y) {
        float pad = r.width() * 0.15f;
        return x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad;
    }

    private boolean hitTurbo(float x, float y) {
        float dx = x - turboCx, dy = y - turboCy;
        float rr = turboR * 1.15f;
        return dx * dx + dy * dy <= rr * rr;
    }

    private void handleTap(float x, float y) {
        Game.State st = game.getState();
        if ((st == Game.State.PLAY || st == Game.State.PAUSE) && hit(btnPause, x, y)) {
            game.togglePause();
            return;
        }
        if (st == Game.State.PLAY) return;

        if (st == Game.State.TITLE) {
            float lx = (x - offX) / scale;
            float ly = (y - offY) / scale;
            if (lx >= 245f && ly <= 26f) {      // زرار الصوت فوق على اليمين
                game.toggleSound();
                return;
            }
            game.tapStart();
        } else if (st == Game.State.PAUSE) {
            game.togglePause();
        } else if (st == Game.State.OVER) {
            game.tapStart();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int idx = e.getActionIndex();
            handleTap(e.getX(idx), e.getY(idx));
        }

        boolean l = false, r = false, t = false;
        if (action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                if (action == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) continue;
                float x = e.getX(i), y = e.getY(i);
                if (hit(btnLeft, x, y)) l = true;
                if (hit(btnRight, x, y)) r = true;
                if (hitTurbo(x, y)) t = true;
            }
        }
        touchLeft = l;
        touchRight = r;
        touchTurbo = t;
        applyInput();
        return true;
    }

    private void applyInput() {
        game.inLeft = touchLeft || keyLeft;
        game.inRight = touchRight || keyRight;
        game.inTurbo = touchTurbo || keyTurbo;
    }

    // =====================================================================
    //                    كيبورد / دراع (للمحاكي أو Bluetooth)
    // =====================================================================
    public boolean handleKey(int keyCode, boolean down, boolean repeat) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_A:
                keyLeft = down;
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_D:
                keyRight = down;
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_W:
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_BUTTON_A:
                keyTurbo = down;
                if (down && !repeat && game.getState() != Game.State.PLAY) game.tapStart();
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_P:
            case KeyEvent.KEYCODE_BUTTON_START:
                if (down && !repeat) game.togglePause();
                break;
            default:
                return false;
        }
        applyInput();
        return true;
    }

    /** زرار الرجوع: pause أثناء اللعب، وخروج من التطبيق من شاشة البداية. */
    public boolean handleBack() {
        return game.goBack();
    }
}
