package dev.aurora;

public final class Theme {
    public static final String[] NAMES = {"Aurora", "Sunset", "Ocean", "Sakura", "Mono"};
    private static final int[][] COLORS = {
        {0x7C5CFF, 0x2EE6C8}, {0xFF5E62, 0xFFC371}, {0x2193FF, 0x6DF0FF},
        {0xFF7EB3, 0xFFD1E3}, {0xFFFFFF, 0x8A8A8A}
    };

    public static int index() {
        return Math.floorMod(Config.get().theme, NAMES.length);
    }

    /** Animated gradient between the two theme colors, fully opaque. */
    public static int color(float offset) {
        float t = (float) (Math.sin(System.currentTimeMillis() / 600.0 + offset) * 0.5 + 0.5);
        int a = COLORS[index()][0], b = COLORS[index()][1];
        return 0xFF000000 | mix(a >> 16, b >> 16, t) << 16 | mix(a >> 8, b >> 8, t) << 8 | mix(a, b, t);
    }

    private static int mix(int a, int b, float t) {
        return Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
    }

    public static int alpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return a << 24 | color & 0xFFFFFF;
    }
}
