package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Module;
import dev.aurora.Theme;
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
    private static int tab;

    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    private EditBox name;

    public MenuScreen() {
        super(Component.literal("Aurora Visuals"));
    }

    static MenuScreen configTab() {
        tab = 1;
        return new MenuScreen();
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
                if (index == 2) {
                    minecraft.setScreen(new HudEditorScreen());
                } else {
                    tab = index;
                    rebuildWidgets();
                }
            });
        }
        switch (tab) {
            case 0 -> modules(g, mx, my);
            case 1 -> configs(g, mx, my);
            default -> music(g, mx, my);
        }
    }

    private void modules(GuiGraphics g, int mx, int my) {
        Module.Category[] categories = java.util.Arrays.stream(Module.Category.values())
                .filter(c -> c != Module.Category.HUD).toArray(Module.Category[]::new);
        int col = Math.min(104, (width - 24) / categories.length);
        int left = (width - col * categories.length - 4 * (categories.length - 1)) / 2;
        for (Module.Category c : categories) {
            int x = left + java.util.Arrays.asList(categories).indexOf(c) * (col + 4), y = 40;
            g.fill(x, y, x + col, y + 18, 0xF4101016);
            g.fill(x, y + 17, x + col, y + 18, Theme.color(c.ordinal()));
            g.drawCenteredString(font, c.name(), x + col / 2, y + 5, 0xFFFFFFFF);
            y += 18;
            for (Module m : Module.values()) {
                // HUD mods are switched only from the list in the HUD editor.
                if (m.category != c || HudEditorScreen.modules().contains(m)) continue;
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
        button(g, x, y + 28, 260, 18, "GUI 3D: " + (Config.get().gui3d ? "ON" : "OFF"), Config.get().gui3d, mx, my, this::toggle3d);
    }

    private void toggle3d() {
        Config.get().gui3d = !Config.get().gui3d;
        Config.save();
        if (Config.get().gui3d) {
            tab = 0;
            minecraft.setScreen(Menu3DScreen.open());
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

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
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
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
