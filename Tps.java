package dev.aurora.hud;

import java.util.ArrayDeque;
import java.util.Deque;

/** Estimates server TPS from how fast the server's game time advances between time packets. */
public final class Tps {
    private static final Deque<Float> SAMPLES = new ArrayDeque<>();
    private static long lastNanos, lastGameTime;

    public static void onTime(long gameTime) {
        long now = System.nanoTime();
        long ticks = gameTime - lastGameTime;
        double seconds = (now - lastNanos) / 1e9;
        if (lastNanos != 0 && ticks > 0 && ticks <= 100 && seconds > 0.2 && seconds < 30) {
            SAMPLES.add((float) Math.min(20, ticks / seconds));
            if (SAMPLES.size() > 6) SAMPLES.removeFirst();
        }
        lastNanos = now;
        lastGameTime = gameTime;
    }

    public static void reset() {
        SAMPLES.clear();
        lastNanos = 0;
    }

    public static String text() {
        if (SAMPLES.isEmpty()) return "TPS: --";
        float sum = 0;
        for (float s : SAMPLES) sum += s;
        return String.format("TPS: %.1f", sum / SAMPLES.size());
    }
}
