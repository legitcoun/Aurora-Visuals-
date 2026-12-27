package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Module;
import dev.aurora.Theme;
import dev.aurora.hud.Element;
import dev.aurora.lyrics.Lyrics;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Four tabs: module columns, config profiles, HUD styling and music. */
public final class MenuScreen extends Screen {
    private static final String[] TABS = {"Modules", "Config", "HUD", "Spotify"};
    private static final int[] SWATCHES = {0, 0xFFFFFF, 0x101018, 0xFF5555, 0xFFAA33, 0xFFFF55, 0x55FF88, 0x55DDFF, 0x5577FF, 0xAA66FF, 0xFF77CC};
    private static int tab;
    private static Element selected = Element.WATERMARK;

    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    private EditBox name;
    private int sliderX = -1;

    public MenuScreen() {
        super(Component.literal("Aurora Visuals"));
    }

    @Override
    protected void init() {
        name = null;
        if (tab == 1) {
            name = new EditBox(font, width / 2 - 130, 48, 180, 18, Component.literal("Config name"));
            name.setMaxLength(24);
            addRenderableWidget(name);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xB0050508);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        hits.clear();
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            int x = width / 2 - 142 + i * 72;
            button(g, x, 10, 68, 18, TABS[i], tab == i, mx, my, () -> {
                tab = index;
                rebuildWidgets();
            });
        }
        switch (tab) {
            case 0 -> modules(g, mx, my);
            case 1 -> configs(g, mx, my);
            case 2 -> hud(g, mx, my);
            default -> music(g, mx, my);
        }
    }

    private void modules(GuiGraphics g, int mx, int my) {
        Module.Category[] categories = Module.Category.values();
        int col = Math.min(104, (width - 24) / categories.length);
        int left = (width - col * categories.length - 4 * (categories.length - 1)) / 2;
        for (Module.Category c : categories) {
            int x = left + c.ordinal() * (col + 4), y = 40;
            g.fill(x, y, x + col, y + 18, 0xF4101016);
            g.fill(x, y + 17, x + col, y + 18, Theme.color(c.ordinal()));
            g.drawCenteredString(font, c.name(), x + col / 2, y + 5, 0xFFFFFFFF);
            y += 18;
            for (Module m : Module.values()) {
                if (m.category != c) continue;
                boolean hover = mx >= x && mx < x + col && my >= y && my < y + 15;
                g.fill(x, y, x + col, y + 15, hover ? 0xF0262634 : 0xE0181820);
                if (m.on()) g.fill(x, y, x + 2, y + 15, Theme.color(y * 0.03f));
                g.drawString(font, font.plainSubstrByWidth(m.title, col - 8), x + 6, y + 4, m.on() ? Theme.color(y * 0.03f) : 0xFF8A8A9A, false);
                hits.add(new Hit(x, y, col, 15, m::toggle));
                y += 15;
            }
            g.fill(x, y, x + col, y + 3, 0xE0181820);
        }
    }

    private void configs(GuiGraphics g, int mx, int my) {
        int x = width / 2 - 130;
        g.drawString(font, "Nazwa configu:", x, 37, 0xFFB8B8C8, false);
        button(g, x + 186, 48, 74, 18, "Zapisz", true, mx, my, () -> Config.saveProfile(name.getValue()));
        int y = 72;
        for (String profile : Config.profiles().stream().limit(6).toList()) {
            g.fill(x, y, x + 180, y + 18, 0xE0181820);
            g.drawString(font, profile, x + 6, y + 5, 0xFFFFFFFF, false);
            button(g, x + 186, y, 46, 18, "Wczytaj", false, mx, my, () -> Config.loadProfile(profile));
            button(g, x + 236, y, 24, 18, "X", false, mx, my, () -> Config.deleteProfile(profile));
            y += 20;
        }
        button(g, x, y + 6, 260, 18, "Motyw: " + Theme.NAMES[Theme.index()], true, mx, my, () -> {
            Config.get().theme = Theme.index() + 1;
            Config.save();
        });
    }

    private void hud(GuiGraphics g, int mx, int my) {
        int x = width / 2 - 160, y = 38;
        for (Element e : Element.values()) {
            button(g, x, y, 100, 15, e.module.title, e == selected, mx, my, () -> selected = e);
            y += 16;
        }
        String key = selected.name();
        x += 112;
        button(g, x, 38, 208, 18, selected.module.on() ? "Widoczny: TAK" : "Widoczny: NIE", selected.module.on(), mx, my, selected.module::toggle);
        g.drawString(font, "Kolor tekstu (A = domyslny)", x, 64, 0xFFB8B8C8, false);
        swatches(g, x, 76, Config.get().textColors.getOrDefault(key, 0), c -> Config.get().textColors.put(key, c));
        g.drawString(font, "Kolor tla (A = domyslny)", x, 98, 0xFFB8B8C8, false);
        swatches(g, x, 110, Config.get().bgColors.getOrDefault(key, 0), c -> Config.get().bgColors.put(key, c));
        float alpha = Config.get().bgAlphas.getOrDefault(key, 0.63f);
        g.drawString(font, "Krycie tla: " + Math.round(alpha * 100) + "%", x, 132, 0xFFB8B8C8, false);
        g.fill(x, 144, x + 208, 150, 0xFF2A2A36);
        g.fill(x, 144, x + Math.round(208 * alpha), 150, Theme.color(0));
        sliderX = x;
        button(g, x, 160, 208, 20, "Przesuwaj elementy", true, mx, my, () -> minecraft.setScreen(new HudEditorScreen()));
    }

    private void swatches(GuiGraphics g, int x, int y, int current, java.util.function.IntConsumer set) {
        for (int i = 0; i < SWATCHES.length; i++) {
            int color = SWATCHES[i], sx = x + i * 19;
            g.fill(sx - 1, y - 1, sx + 17, y + 17, color == current ? 0xFFFFFFFF : 0xFF303040);
            g.fill(sx, y, sx + 16, y + 16, color == 0 ? 0xFF181820 : 0xFF000000 | color);
            if (color == 0) g.drawString(font, "A", sx + 5, y + 4, 0xFFFFFFFF, false);
            hits.add(new Hit(sx, y, 16, 16, () -> {
                set.accept(color);
                Config.save();
            }));
        }
    }

    private void music(GuiGraphics g, int mx, int my) {
        int x = width / 2 - 130;
        g.fill(x, 40, x + 260, 170, 0xE0181820);
        String title = Lyrics.title();
        g.drawCenteredString(font, font.plainSubstrByWidth(title.isEmpty() ? "Wlacz muzyke w Spotify" : title, 250), width / 2, 50, Theme.color(0));
        long pos = Lyrics.position(), length = Lyrics.duration();
        if (length > 0) {
            g.fill(x + 10, 66, x + 250, 70, 0xFF2A2A36);
            g.fill(x + 10, 66, x + 10 + (int) (240 * Math.min(1.0, (double) pos / length)), 70, Theme.color(1));
            g.drawCenteredString(font, time(pos) + " / " + time(length) + (Lyrics.playing() ? "" : "  (pauza)"), width / 2, 76, 0xFFB8B8C8);
        }
        List<Lyrics.Line> lines = Lyrics.lines();
        int current = 0;
        while (current + 1 < lines.size() && lines.get(current + 1).time() <= pos) current++;
        for (int i = -2; i <= 2; i++) {
            int n = current + i;
            if (n >= 0 && n < lines.size()) {
                g.drawCenteredString(font, font.plainSubstrByWidth(lines.get(n).text(), 250), width / 2, 118 + i * 14, i == 0 ? 0xFFFFFFFF : 0xFF77778A);
            }
        }
        button(g, x, 176, 128, 18, "Tekst: " + (Module.LYRICS.on() ? "ON" : "OFF"), Module.LYRICS.on(), mx, my, Module.LYRICS::toggle);
        button(g, x + 132, 176, 128, 18, "Auto wykrywanie", false, mx, my, Lyrics::auto);
        button(g, x, 198, 128, 18, "Tekst -0.5 s", false, mx, my, () -> offset(-500));
        button(g, x + 132, 198, 128, 18, "Tekst +0.5 s", false, mx, my, () -> offset(500));
    }

    private static void offset(int ms) {
        Config.get().lyricsOffsetMs += ms;
        Config.save();
    }

    private static String time(long ms) {
        return String.format("%d:%02d", ms / 60000, ms / 1000 % 60);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, boolean on, int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xF02C2C3E : 0xE0181820);
        if (on) g.fill(x, y + h - 1, x + w, y + h, Theme.color(x * 0.02f));
        g.drawCenteredString(font, font.plainSubstrByWidth(text, w - 4), x + w / 2, y + (h - 8) / 2, on ? 0xFFFFFFFF : 0xFFA0A0B0);
        hits.add(new Hit(x, y, w, h, action));
    }

    private boolean slide(double mx, double my) {
        if (tab != 2 || my < 141 || my > 154 || mx < sliderX - 4 || mx > sliderX + 212) return false;
        Config.get().bgAlphas.put(selected.name(), (float) Math.max(0, Math.min(1, (mx - sliderX) / 208)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (slide(mx, my)) return true;
            for (Hit h : List.copyOf(hits)) {
                if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                    h.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return slide(mx, my) || super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
