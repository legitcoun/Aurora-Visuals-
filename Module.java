package dev.aurora;

public enum Module {
    WATERMARK("Watermark", Category.HUD, true),
    INFO("FPS / Ping", Category.HUD, true),
    KEYSTROKES("Keystrokes + CPS", Category.HUD, true),
    ARMOR("Armor HUD", Category.HUD, true),
    EFFECTS("Potion HUD", Category.HUD, true),
    TARGET("Target HUD", Category.HUD, true),
    COMBO("Combo counter", Category.HUD, true),
    CROSSHAIR("Crosshair ring", Category.HUD, false),
    TPS("TPS", Category.HUD, true),
    JUMP_CIRCLE("Jump circles", Category.WORLD, true),
    HIT_PARTICLES("Hit particles", Category.WORLD, true),
    HIT_BUBBLES("Hit bubbles", Category.WORLD, true),
    KILL_EFFECT("Kill effect", Category.WORLD, true),
    TRAIL("Trail", Category.WORLD, true),
    CHINA_HAT("China hat (F5)", Category.WORLD, true),
    TARGET_RING("Target ring", Category.WORLD, true),
    FIREFLIES("Fireflies", Category.WORLD, true),
    LYRICS("Lyrics flow", Category.MUSIC, true),
    SCREEN_STARS("Screen stars", Category.EXTRA, true),
    SNOW("Snow", Category.EXTRA, false),
    STAR_ORBIT("Star orbit (F5)", Category.EXTRA, true),
    HALO("Halo (F5)", Category.EXTRA, false),
    HIT_MARKER("Hit marker", Category.EXTRA, true),
    HIT_SOUND("Hit sound", Category.EXTRA, false),
    DAMAGE_NUMBERS("Damage numbers", Category.EXTRA, true),
    TOGGLE_SPRINT("Toggle sprint", Category.EXTRA, false),
    COORDS("Coordinates", Category.HUD, true),
    TOTEMS("Totem counter", Category.HUD, true);

    public enum Category { HUD, WORLD, MUSIC, EXTRA }

    public final String title;
    public final Category category;
    public final boolean byDefault;

    Module(String title, Category category, boolean byDefault) {
        this.title = title;
        this.category = category;
        this.byDefault = byDefault;
    }

    public boolean on() {
        return Config.get().modules.getOrDefault(name(), byDefault);
    }

    public void toggle() {
        Config.get().modules.put(name(), !on());
        Config.save();
    }
}
