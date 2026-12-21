package com.rashadooz.carrace;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * تقدم اللاعب المحفوظ على الجهاز: العملات، السيارات المملوكة، مستويات التطوير، الإعدادات.
 */
public final class Profile {

    private final SharedPreferences sp;

    public int coins;
    public int selected;
    public int best;
    public final boolean[] owned = new boolean[Cars.COUNT];
    public final int[][] lv = new int[Cars.COUNT][Cars.PARTS];

    // إعدادات
    public boolean sound = true;
    public boolean engine = true;
    public boolean vibration = true;
    public int volume = 3;      // 0..3  => 25% .. 100%
    public int quality = 1;     // 0 منخفضة، 1 عالية

    public Profile(Context ctx) {
        sp = ctx.getSharedPreferences("rashadooz_race", Context.MODE_PRIVATE);
        load();
    }

    public float volumeF() {
        return 0.25f * (volume + 1);
    }

    private void load() {
        boolean first = !sp.getBoolean("init", false);
        coins = sp.getInt("coins", first ? 150 : 0);   // هدية البداية
        selected = sp.getInt("selected", 0);
        best = sp.getInt("best", 0);
        sound = sp.getBoolean("sound", true);
        engine = sp.getBoolean("engine", true);
        vibration = sp.getBoolean("vibration", true);
        volume = sp.getInt("volume", 3);
        quality = sp.getInt("quality", 1);
        for (int c = 0; c < Cars.COUNT; c++) {
            owned[c] = c == 0 || sp.getBoolean("own" + c, false);
            for (int p = 0; p < Cars.PARTS; p++) lv[c][p] = sp.getInt("lv" + c + "_" + p, 0);
        }
        if (!owned[selected]) selected = 0;
        if (first) save();
    }

    public void save() {
        SharedPreferences.Editor e = sp.edit();
        e.putBoolean("init", true);
        e.putInt("coins", coins);
        e.putInt("selected", selected);
        e.putInt("best", best);
        e.putBoolean("sound", sound);
        e.putBoolean("engine", engine);
        e.putBoolean("vibration", vibration);
        e.putInt("volume", volume);
        e.putInt("quality", quality);
        for (int c = 0; c < Cars.COUNT; c++) {
            e.putBoolean("own" + c, owned[c]);
            for (int p = 0; p < Cars.PARTS; p++) e.putInt("lv" + c + "_" + p, lv[c][p]);
        }
        e.apply();
    }

    public boolean buyCar(int car) {
        if (owned[car]) return false;
        int price = Cars.price(car);
        if (coins < price) return false;
        coins -= price;
        owned[car] = true;
        save();
        return true;
    }

    public boolean upgrade(int car, int part) {
        if (!owned[car]) return false;
        int cur = lv[car][part];
        if (cur >= Cars.MAX_LVL) return false;
        int cost = Cars.upgradeCost(car, part, cur);
        if (coins < cost) return false;
        coins -= cost;
        lv[car][part] = cur + 1;
        save();
        return true;
    }

    public void select(int car) {
        if (owned[car]) {
            selected = car;
            save();
        }
    }

    /** مسح كل التقدم (الإعدادات بتفضل زي ما هي). */
    public void resetProgress() {
        coins = 150;
        selected = 0;
        best = 0;
        for (int c = 0; c < Cars.COUNT; c++) {
            owned[c] = c == 0;
            for (int p = 0; p < Cars.PARTS; p++) lv[c][p] = 0;
        }
        save();
    }
}
