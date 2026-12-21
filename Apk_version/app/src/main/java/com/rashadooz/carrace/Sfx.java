package com.rashadooz.carrace;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;

/**
 * كل الأصوات بتتولد بالكود (Synth) وقت تشغيل التطبيق، فمفيش أي ملف صوت في المشروع.
 *
 * مؤثرات: click, back, coin, nitro, turbo, crash, over, level, buy, upgrade, deny, near
 * + صوت محرك مستمر بيتغير حسب السرعة، وبيزيد فيه صفير لما التيربو يشتغل.
 */
public class Sfx {

    private static final int SR = 22050;

    private static final int CLICK = 0, BACK = 1, COIN = 2, NITRO = 3, TURBO = 4, CRASH = 5,
            OVER = 6, LEVEL = 7, BUY = 8, UPGRADE = 9, DENY = 10, NEAR = 11, COUNT = 12;

    private final AudioTrack[] tracks = new AudioTrack[COUNT];
    private volatile boolean enabled = true;
    private volatile boolean engineEnabled = true;
    private volatile float volume = 1f;

    // محرك العربية
    private AudioTrack engTrack;
    private Thread engThread;
    private volatile boolean engRun;
    private volatile boolean engActive;
    private volatile float engSpeed;
    private volatile boolean engTurbo;

    public Sfx() {
        try {
            tracks[CLICK] = makeStatic(tone(900, 1400, 45, 0.5f, 0, 1.5f));
            tracks[BACK] = makeStatic(tone(700, 450, 70, 0.5f, 0, 1.5f));
            tracks[COIN] = makeStatic(cat(tone(988, 988, 55, 0.45f, 1, 1.2f), tone(1319, 1319, 140, 0.45f, 1, 2f)));
            tracks[NITRO] = makeStatic(mix(tone(350, 1300, 220, 0.45f, 2, 1f), tone(700, 2600, 220, 0.15f, 0, 1f)));
            tracks[TURBO] = makeStatic(mix(noise(380, 0.55f, 0.3f, 1.2f, 3), tone(120, 520, 380, 0.35f, 2, 0.8f)));
            tracks[CRASH] = makeStatic(mix(noise(520, 0.95f, 0.14f, 1.6f, 5), tone(110, 38, 400, 0.85f, 0, 1.2f)));
            tracks[OVER] = makeStatic(cat(tone(440, 440, 150, 0.5f, 3, 1f), tone(370, 370, 150, 0.5f, 3, 1f),
                    tone(294, 294, 150, 0.5f, 3, 1f), tone(196, 196, 320, 0.5f, 3, 1.5f)));
            tracks[LEVEL] = makeStatic(cat(tone(523, 523, 80, 0.45f, 1, 1.2f), tone(659, 659, 80, 0.45f, 1, 1.2f),
                    tone(784, 784, 80, 0.45f, 1, 1.2f), tone(1047, 1047, 220, 0.45f, 1, 2f)));
            tracks[BUY] = makeStatic(cat(tone(784, 784, 70, 0.45f, 0, 1f), tone(1047, 1047, 70, 0.45f, 0, 1f),
                    tone(1568, 1568, 240, 0.45f, 0, 2.5f)));
            tracks[UPGRADE] = makeStatic(mix(tone(300, 1000, 240, 0.5f, 2, 1f), tone(1320, 1320, 220, 0.3f, 0, 2f)));
            tracks[DENY] = makeStatic(cat(tone(190, 190, 90, 0.5f, 1, 0.8f), new float[SR / 25],
                    tone(150, 150, 140, 0.5f, 1, 1f)));
            tracks[NEAR] = makeStatic(mix(noise(150, 0.35f, 0.5f, 1.5f, 9), tone(500, 1500, 150, 0.2f, 0, 1f)));
        } catch (Throwable ignored) {
            // لو الجهاز مش بيدعم الصوت، اللعبة تكمل بدون صوت
        }
    }

    // =====================================================================
    //                              Synth
    // =====================================================================
    /** wave: 0 sine, 1 square (ناعم), 2 saw, 3 triangle */
    private static float[] tone(float f0, float f1, int ms, float vol, int wave, float decay) {
        int n = SR * ms / 1000;
        float[] out = new float[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            double f = f0 + (f1 - f0) * t;
            ph += f / SR;
            ph -= Math.floor(ph);
            float v;
            switch (wave) {
                case 1:
                    v = ph < 0.5 ? 0.7f : -0.7f;
                    break;
                case 2:
                    v = (float) (2 * ph - 1);
                    break;
                case 3:
                    v = (float) (ph < 0.5 ? 4 * ph - 1 : 3 - 4 * ph);
                    break;
                default:
                    v = (float) Math.sin(2 * Math.PI * ph);
                    break;
            }
            float env = (float) Math.pow(1f - t, decay);
            float attack = Math.min(1f, i / (SR * 0.003f));
            out[i] = v * vol * env * attack;
        }
        return out;
    }

    private static float[] noise(int ms, float vol, float lp, float decay, long seed) {
        int n = SR * ms / 1000;
        float[] out = new float[n];
        Random r = new Random(seed);
        float y = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            float x = r.nextFloat() * 2f - 1f;
            y += lp * (x - y);
            out[i] = y * vol * (float) Math.pow(1f - t, decay) * Math.min(1f, i / (SR * 0.004f));
        }
        return out;
    }

    private static float[] mix(float[] a, float[] b) {
        float[] out = new float[Math.max(a.length, b.length)];
        for (int i = 0; i < a.length; i++) out[i] += a[i];
        for (int i = 0; i < b.length; i++) out[i] += b[i];
        return out;
    }

    private static float[] cat(float[]... parts) {
        int n = 0;
        for (float[] p : parts) n += p.length;
        float[] out = new float[n];
        int o = 0;
        for (float[] p : parts) {
            System.arraycopy(p, 0, out, o, p.length);
            o += p.length;
        }
        return out;
    }

    private static short[] pcm(float[] f) {
        short[] s = new short[f.length];
        for (int i = 0; i < f.length; i++) {
            float v = Math.max(-1f, Math.min(1f, f[i]));
            s[i] = (short) (v * 30000f);
        }
        return s;
    }

    private static AudioTrack makeStatic(float[] samples) {
        try {
            short[] data = pcm(samples);
            AudioTrack t = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(data.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            t.write(data, 0, data.length);
            return t;
        } catch (Throwable e) {
            return null;
        }
    }

    private void play(int id) {
        if (!enabled) return;
        AudioTrack t = tracks[id];
        if (t == null) return;
        try {
            if (t.getPlayState() != AudioTrack.PLAYSTATE_STOPPED) t.stop();
            t.reloadStaticData();
            t.setVolume(volume);
            t.play();
        } catch (Throwable ignored) {
        }
    }

    // =====================================================================
    //                           واجهة الاستخدام
    // =====================================================================
    public void click() { play(CLICK); }
    public void back() { play(BACK); }
    public void coin() { play(COIN); }
    public void nitro() { play(NITRO); }
    public void turbo() { play(TURBO); }
    public void crash() { play(CRASH); }
    public void over() { play(OVER); }
    public void level() { play(LEVEL); }
    public void buy() { play(BUY); }
    public void upgrade() { play(UPGRADE); }
    public void deny() { play(DENY); }
    public void near() { play(NEAR); }

    public void setEnabled(boolean on) { enabled = on; }
    public void setEngineEnabled(boolean on) { engineEnabled = on; }
    public void setVolume(float v) { volume = v; }

    /** بيتنادى كل فريم من اللعبة: هل المحرك شغال، والسرعة، والتيربو. */
    public void setEngine(boolean active, float speed, boolean turbo) {
        engActive = active;
        engSpeed = speed;
        engTurbo = turbo;
    }

    // =====================================================================
    //                            صوت المحرك
    // =====================================================================
    public void resume() {
        if (engRun) return;
        try {
            int minBuf = AudioTrack.getMinBufferSize(SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            int chunk = SR / 50;   // 20ms
            engTrack = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(Math.max(minBuf, chunk * 2 * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            engTrack.play();
            engRun = true;
            engThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    engineLoop();
                }
            }, "EngineSound");
            engThread.start();
        } catch (Throwable e) {
            engRun = false;
            engTrack = null;
        }
    }

    public void pause() {
        engRun = false;
        if (engThread != null) {
            try {
                engThread.join(500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            engThread = null;
        }
        if (engTrack != null) {
            try {
                engTrack.stop();
                engTrack.release();
            } catch (Throwable ignored) {
            }
            engTrack = null;
        }
    }

    private void engineLoop() {
        final int chunk = SR / 50;
        final short[] buf = new short[chunk];
        final Random r = new Random(1);
        double ph = 0, ph2 = 0;
        float lp = 0f, gain = 0f;
        while (engRun) {
            float target = (engActive && engineEnabled && enabled) ? 1f : 0f;
            float tn = Math.min(1f, engSpeed / 600f);
            boolean turbo = engTurbo;
            double f = 38 + tn * 95 + (turbo ? 16 : 0);
            double wf = 900 + tn * 700;
            for (int i = 0; i < chunk; i++) {
                gain += (target - gain) * 0.002f;
                ph += f / SR;
                ph -= Math.floor(ph);
                ph2 += wf / SR;
                ph2 -= Math.floor(ph2);
                float saw = (float) (2 * ph - 1);
                float sq = ph < 0.5 ? 1f : -1f;
                float h2 = (float) Math.sin(4 * Math.PI * ph);
                float raw = 0.45f * saw + 0.25f * sq + 0.3f * h2;
                lp += 0.2f * (raw - lp);
                float whine = turbo ? 0.1f * (float) Math.sin(2 * Math.PI * ph2) : 0f;
                float v = (lp * 0.5f + (r.nextFloat() * 2f - 1f) * 0.03f + whine) * gain * 0.4f;
                buf[i] = (short) (Math.max(-1f, Math.min(1f, v)) * 30000f);
            }
            try {
                engTrack.setVolume(volume);
                engTrack.write(buf, 0, chunk);
            } catch (Throwable e) {
                break;
            }
        }
    }

    public void release() {
        pause();
        for (int i = 0; i < COUNT; i++) {
            if (tracks[i] != null) {
                try {
                    tracks[i].release();
                } catch (Throwable ignored) {
                }
                tracks[i] = null;
            }
        }
    }
}
