package com.rashadooz.carrace;

import android.media.AudioManager;
import android.media.ToneGenerator;

/**
 * مؤثرات صوتية بسيطة بتتولد من النظام نفسه (ToneGenerator)،
 * فمش محتاجين أي ملفات صوت داخل المشروع.
 */
public class Sfx {

    private ToneGenerator tg;
    public volatile boolean enabled = true;

    public Sfx() {
        try {
            tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 70);
        } catch (RuntimeException e) {
            tg = null;
        }
    }

    private void play(int tone, int ms) {
        if (!enabled || tg == null) return;
        try {
            tg.startTone(tone, ms);
        } catch (RuntimeException ignored) {
            // الصوت مش أساسي، نكمل عادي
        }
    }

    public void coin() {
        play(ToneGenerator.TONE_DTMF_9, 70);
    }

    public void nitro() {
        play(ToneGenerator.TONE_PROP_ACK, 120);
    }

    public void crash() {
        play(ToneGenerator.TONE_SUP_ERROR, 250);
    }

    public void levelUp() {
        play(ToneGenerator.TONE_PROP_BEEP2, 150);
    }

    public void release() {
        if (tg != null) {
            tg.release();
            tg = null;
        }
    }
}
