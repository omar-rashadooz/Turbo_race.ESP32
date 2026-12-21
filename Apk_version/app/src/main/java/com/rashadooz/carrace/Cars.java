package com.rashadooz.carrace;

/**
 * جدول السيارات الـ 16 (مرتبة تصاعدياً في القوة) وقطع التطوير وقوانين الأسعار والإحصائيات.
 */
public final class Cars {
    private Cars() {
    }

    public static final int COUNT = 16;
    public static final int PARTS = 5;
    public static final int MAX_LVL = 4;          // 4 تعديلات لكل قطعة

    public static final int P_ENGINE = 0;
    public static final int P_TURBO = 1;
    public static final int P_CHASSIS = 2;
    public static final int P_TIRES = 3;
    public static final int P_TRANS = 4;

    public static final String[] PART_NAMES = {"ENGINE", "TURBO", "CHASSIS", "TIRES", "TRANSMISSION"};
    public static final String[] PART_DESC = {"Top speed", "Nitro power", "Handling + lives", "Grip + recovery", "Acceleration"};
    private static final int[] PART_BASE = {120, 150, 100, 80, 110};

    public static final class Model {
        public final String name;
        public final int body;
        public final int accent;
        public final int style;      // 0 هاتشباك ... 4 سوبر كار

        Model(String name, int body, int accent, int style) {
            this.name = name;
            this.body = body;
            this.accent = accent;
            this.style = style;
        }
    }

    public static final Model[] MODELS = {
            new Model("Rookie Hatch", 0xFFB0B8C1, 0xFF6C7782, 0),
            new Model("City Zip", 0xFFF2C230, 0xFF3A3A3A, 0),
            new Model("Street Runner", 0xFF35C47A, 0xFF1B6B45, 1),
            new Model("Urban Sedan", 0xFF4A7BD0, 0xFFB8D0FF, 1),
            new Model("Sport Coupe", 0xFFE0383E, 0xFFFFFFFF, 2),
            new Model("Drift King", 0xFFFF7A1A, 0xFF222222, 2),
            new Model("Hyper Hatch", 0xFF8E4DFF, 0xFF33E0FF, 3),
            new Model("Road Phantom", 0xFF2B2F3A, 0xFFB0B8FF, 2),
            new Model("Night Viper", 0xFF0F8F4F, 0xFFC8FF3A, 3),
            new Model("Storm GT", 0xFF16B8C8, 0xFFFFFFFF, 3),
            new Model("Apex Turbo", 0xFFC4122E, 0xFFFFD23A, 4),
            new Model("Thunder R", 0xFF1E6BFF, 0xFFFFFFFF, 4),
            new Model("Vortex X", 0xFFE0209A, 0xFF35F0FF, 4),
            new Model("Blaze Hyper", 0xFFFF4A12, 0xFFFFE14A, 4),
            new Model("Quantum S", 0xFFE9EEF5, 0xFF4B7BFF, 4),
            new Model("Rashadooz Prime", 0xFFFFC21A, 0xFF1A1A2E, 4)
    };

    /** سعر شراء السيارة (الأولى مجانية). */
    public static int price(int car) {
        return car == 0 ? 0 : 45 * car * car + 60 * car;
    }

    /** سعر الانتقال من المستوى lvl إلى lvl+1 للقطعة. */
    public static int upgradeCost(int car, int part, int lvl) {
        return Math.round(PART_BASE[part] * (lvl + 1) * (1f + car * 0.35f));
    }

    public static String tier(int car) {
        if (car < 4) return "ROOKIE";
        if (car < 8) return "STREET";
        if (car < 12) return "PRO";
        return "LEGEND";
    }

    public static int tierColor(int car) {
        if (car < 4) return 0xFF9AA6C4;
        if (car < 8) return 0xFF3DE08A;
        if (car < 12) return 0xFF35E0FF;
        return 0xFFFFC83D;
    }

    public static final class Stats {
        public float cruise, turboMul, nitroDrain, nitroRegen, accel, latMax, latAccel, crashKeep;
        public int lives, hp;
        public float barSpeed, barAccel, barHandling, barNitro;
    }

    private static float norm(float v, float lo, float hi) {
        float t = (v - lo) / (hi - lo);
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        return 0.1f + 0.9f * t;
    }

    /** الإحصائيات النهائية للسيارة بعد التطويرات. */
    public static Stats stats(int car, int[] lv) {
        Stats s = new Stats();
        s.cruise = 170f + car * 11f + lv[P_ENGINE] * 14f;
        s.turboMul = 1.35f + lv[P_TURBO] * 0.06f + car * 0.005f;
        s.nitroDrain = 34f - lv[P_TURBO] * 3f;
        s.nitroRegen = 11f + lv[P_TURBO] * 2f;
        s.accel = 150f + car * 6f + lv[P_TRANS] * 22f;
        s.latMax = 140f + car * 4f + lv[P_CHASSIS] * 9f;
        s.latAccel = 1200f + car * 20f + lv[P_TIRES] * 200f;
        s.lives = 3 + lv[P_CHASSIS] / 2;
        s.crashKeep = 0.55f + lv[P_TIRES] * 0.05f;

        int sum = 0;
        for (int i = 0; i < PARTS; i++) sum += lv[i];
        s.hp = 80 + car * 50 + sum * 12;

        s.barSpeed = norm(s.cruise, 170f, 400f);
        s.barAccel = norm(s.accel, 150f, 330f);
        s.barHandling = norm(s.latMax * 0.5f + s.latAccel * 0.02f, 94f, 164f);
        s.barNitro = norm((s.turboMul - 1.35f) + (34f - s.nitroDrain) * 0.02f + (s.nitroRegen - 11f) * 0.01f, 0f, 0.64f);
        return s;
    }
}
