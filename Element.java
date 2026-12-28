package dev.aurora.hud;

import dev.aurora.Config;
import dev.aurora.Module;

/** Draggable HUD boxes with their size and default position. */
public enum Element {
    WATERMARK(Module.WATERMARK, 120, 16, 0.01f, 0.02f),
    INFO(Module.INFO, 100, 16, 0.01f, 0.10f),
    KEYSTROKES(Module.KEYSTROKES, 66, 68, 0.01f, 0.70f),
    ARMOR(Module.ARMOR, 80, 20, 0.62f, 0.86f),
    EFFECTS(Module.EFFECTS, 120, 60, 0.01f, 0.30f),
    TARGET(Module.TARGET, 140, 40, 0.55f, 0.55f),
    COMBO(Module.COMBO, 70, 16, 0.46f, 0.62f),
    LYRICS(Module.LYRICS, 220, 76, 0.70f, 0.05f),
    TPS(Module.TPS, 70, 16, 1f, 1f),
    COORDS(Module.COORDS, 130, 16, 0.01f, 0.18f),
    TOTEMS(Module.TOTEMS, 40, 20, 0.55f, 0.86f),
    INVENTORY(Module.INVENTORY, 166, 58, 0.99f, 0.75f);

    public final Module module;
    public final int width, height;
    private final float defX, defY;

    Element(Module module, int width, int height, float defX, float defY) {
        this.module = module;
        this.width = width;
        this.height = height;
        this.defX = defX;
        this.defY = defY;
    }

    public float scale() {
        return Math.max(0.5f, Math.min(2f, Config.get().scales.getOrDefault(name(), 1f)));
    }

    public float opacity() {
        return Math.max(0.15f, Math.min(1f, Config.get().opacities.getOrDefault(name(), 1f)));
    }

    public int scaledWidth() {
        return Math.round(width * scale());
    }

    public int scaledHeight() {
        return Math.round(height * scale());
    }

    private float[] pos() {
        float[] p = Config.get().positions.get(name());
        return p != null && p.length == 2 ? p : new float[] {defX, defY};
    }

    public int x(int screenWidth) {
        return Math.max(0, Math.min(screenWidth - scaledWidth(), Math.round(pos()[0] * screenWidth)));
    }

    public int y(int screenHeight) {
        return Math.max(0, Math.min(screenHeight - scaledHeight(), Math.round(pos()[1] * screenHeight)));
    }

    public void move(int x, int y, int screenWidth, int screenHeight) {
        Config.get().positions.put(name(), new float[] {(float) x / screenWidth, (float) y / screenHeight});
    }
}
