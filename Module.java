package dev.aurora;

public enum Module {
    WATERMARK("Watermark", Category.HUD, true),
    INFO("FPS / Ping", Category.HUD, true),
    KEYSTROKES("Keystrokes + CPS", Category.HUD, true),
    ARMOR("Armor HUD", Category.HUD, true),
    EFFECTS("Potion HUD", Category.HUD, true),
    TARGET("Target HUD", Category.COMBAT, true),
    COMBO("Combo counter", Category.COMBAT, true),
    CROSSHAIR("Crosshair ring", Category.HUD, false),
    TPS("TPS", Category.HUD, true),
    JUMP_CIRCLE("Jump circles", Category.WORLD, true),
    HIT_PARTICLES("Hit particles", Category.COMBAT, true),
    HIT_BUBBLES("Hit bubbles", Category.COMBAT, true),
    KILL_EFFECT("Kill effect", Category.COMBAT, true),
    TRAIL("Trail", Category.COSMETIC, true),
    CHINA_HAT("China hat (F5)", Category.COSMETIC, true),
    TARGET_RING("Target ring", Category.COMBAT, true),
    FIREFLIES("Fireflies", Category.WORLD, true),
    LYRICS("Lyrics flow", Category.MISC, true),
    SCREEN_STARS("Screen stars", Category.WORLD, true),
    SNOW("Snow", Category.WORLD, false),
    STAR_ORBIT("Star orbit (F5)", Category.COSMETIC, true),
    HALO("Halo (F5)", Category.COSMETIC, false),
    HIT_MARKER("Hit marker", Category.COMBAT, true),
    HIT_SOUND("Hit sound", Category.COMBAT, false),
    DAMAGE_NUMBERS("Damage numbers", Category.COMBAT, true),
    TOGGLE_SPRINT("Toggle sprint", Category.MISC, false),
    COORDS("Coordinates", Category.HUD, true),
    TOTEMS("Totem counter", Category.HUD, true),
    KILL_SOUND("Tung tung kill", Category.COMBAT, true),
    BLOCK_OUTLINE("Block highlight", Category.WORLD, true),
    INVENTORY("Inventory HUD", Category.HUD, false);

    public enum Category { COMBAT, WORLD, COSMETIC, HUD, MISC }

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
