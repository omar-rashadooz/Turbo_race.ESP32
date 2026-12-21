package com.rashadooz.carrace;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/**
 * - بيشغّل الـ game loop في Thread لوحده (حوالي 60 فريم).
 * - الرسم بإحداثيات افتراضية: الارتفاع 360 ثابت، والعرض حسب نسبة الشاشة (من غير أطراف سودا).
 * - بيحوّل اللمس لإحداثيات افتراضية ويوزعه حسب الشاشة الحالية (قائمة / جراج / إعدادات / لعب).
 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    /** بيتنفذ من الـ Activity (فتح رابط / خروج). */
    public interface Host {
        void openUrl(String url);

        void quit();
    }

    public static final String DEV_URL = "https://github.com/omar-rashadooz";

    private final Game game;
    private final Renderer renderer = new Renderer();
    private final Ui ui = new Ui();
    private final Host host;
    private final SurfaceHolder holder;

    private Thread thread;
    private volatile boolean running;

    private int sw = 1, sh = 1;
    private float scale = 1f;

    private boolean touchLeft, touchRight, touchTurbo;
    private boolean keyLeft, keyRight, keyTurbo;

    public GameView(Context ctx, Host host) {
        super(ctx);
        this.host = host;
        holder = getHolder();
        holder.addCallback(this);
        game = new Game(ctx);
        setFocusable(true);
        ui.layout(640f);
    }

    // =====================================================================
    //                        دورة حياة الـ Thread
    // =====================================================================
    public void resume() {
        if (running) return;
        game.sfx.resume();
        running = true;
        thread = new Thread(this, "GameLoop");
        thread.start();
    }

    public void pause() {
        game.pauseIfPlaying();
        game.persist();
        running = false;
        if (thread != null) {
            try {
                thread.join(500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            thread = null;
        }
        game.sfx.pause();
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
        scale = sh / Ui.VH;
        ui.layout(sw / scale);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder h) {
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
        c.scale(scale, scale);
        synchronized (game) {
            renderer.draw(c, game, ui);
        }
        c.restore();
    }

    // =====================================================================
    //                               اللمس
    // =====================================================================
    private void handleTap(float x, float y) {
        Game.State st = game.getState();
        final float pad = 3f;
        switch (st) {
            case MENU:
                for (int i = 0; i < 5; i++) {
                    if (!Ui.hit(ui.menu[i], x, y, pad)) continue;
                    game.sfx.click();
                    if (i == 0) game.startGame();
                    else if (i == 1) game.setState(Game.State.GARAGE);
                    else if (i == 2) game.setState(Game.State.SETTINGS);
                    else if (i == 3) host.quit();
                    else host.openUrl(DEV_URL);
                    return;
                }
                break;

            case GARAGE:
                if (Ui.hit(ui.gBack, x, y, pad)) {
                    game.sfx.back();
                    game.setState(Game.State.MENU);
                } else if (Ui.hit(ui.gPrev, x, y, pad)) {
                    game.garagePrev();
                } else if (Ui.hit(ui.gNext, x, y, pad)) {
                    game.garageNext();
                } else if (Ui.hit(ui.gAction, x, y, pad)) {
                    game.garageAction();
                } else {
                    for (int i = 0; i < Cars.PARTS; i++) {
                        if (Ui.hit(ui.gUp[i], x, y, pad)) {
                            game.garageUpgrade(i);
                            break;
                        }
                    }
                }
                break;

            case SETTINGS:
                if (Ui.hit(ui.sBack, x, y, pad)) {
                    game.sfx.back();
                    game.setState(Game.State.MENU);
                } else {
                    for (int i = 0; i < Ui.SETTINGS_ROWS; i++) {
                        if (Ui.hit(ui.sRow[i], x, y, 0f)) {
                            game.settingsTap(i);
                            break;
                        }
                    }
                }
                break;

            case PLAY:
            case PAUSE:
                if (Ui.hit(ui.ctlPause, x, y, 8f)) {
                    game.sfx.click();
                    game.togglePause();
                } else if (st == Game.State.PAUSE) {
                    if (Ui.hit(ui.pause[0], x, y, pad)) {
                        game.sfx.click();
                        game.togglePause();
                    } else if (Ui.hit(ui.pause[1], x, y, pad)) {
                        game.sfx.back();
                        game.quitToMenu();
                    }
                }
                break;

            case OVER:
                if (Ui.hit(ui.over[0], x, y, pad)) {
                    game.sfx.click();
                    game.startGame();
                } else if (Ui.hit(ui.over[1], x, y, pad)) {
                    game.sfx.click();
                    game.setState(Game.State.GARAGE);
                } else if (Ui.hit(ui.over[2], x, y, pad)) {
                    game.sfx.back();
                    game.setState(Game.State.MENU);
                }
                break;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int idx = e.getActionIndex();
            handleTap(e.getX(idx) / scale, e.getY(idx) / scale);
        }

        boolean l = false, r = false, t = false;
        if (game.getState() == Game.State.PLAY
                && action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                if (action == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) continue;
                float x = e.getX(i) / scale, y = e.getY(i) / scale;
                if (Ui.hit(ui.ctlLeft, x, y, 10f)) l = true;
                if (Ui.hit(ui.ctlRight, x, y, 10f)) r = true;
                float dx = x - ui.turboCx, dy = y - ui.turboCy;
                float rr = ui.turboR + 14f;
                if (dx * dx + dy * dy <= rr * rr) t = true;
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
                if (down && !repeat && game.getState() == Game.State.MENU) game.startGame();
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

    /** زرار الرجوع: بيتعامل معاه جوه اللعبة، وفي القائمة الرئيسية بيخرج من التطبيق. */
    public boolean handleBack() {
        return game.goBack();
    }
}
