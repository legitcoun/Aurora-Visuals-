package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Module;
import dev.aurora.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen {
    private static final int COL = 118, ROW = 18;
    private final long opened = System.currentTimeMillis();

    public MenuScreen() {
        super(Component.literal("Aurora Visuals"));
    }

    private int left() {
        return width / 2 - (COL * 3 + 16) / 2;
    }

    private int top() {
        return Math.max(30, height / 2 - 100);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 220f);
        int slide = Math.round((1 - t) * (1 - t) * 30);
        int x = left(), y = top() + slide;

        g.drawCenteredString(font, "✦ AURORA VISUALS ✦", width / 2, y - 18, Theme.color(0));
        for (Module.Category category : Module.Category.values()) {
            int cx = x + category.ordinal() * (COL + 8);
            g.fill(cx, y, cx + COL, y + ROW, 0xF0181824);
            g.fill(cx, y + ROW - 2, cx + COL, y + ROW, Theme.color(category.ordinal()));
            g.drawCenteredString(font, category.name(), cx + COL / 2, y + 4, 0xFFFFFFFF);
            int row = 1;
            for (Module m : Module.values()) {
                if (m.category != category) continue;
                button(g, cx, y + row++ * ROW, m.title, m.on(), mouseX, mouseY);
            }
        }
        button(g, x, bottom() + slide, "Theme: " + Theme.NAMES[Theme.index()], false, mouseX, mouseY);
        button(g, x + COL + 8, bottom() + slide, "Edit HUD", false, mouseX, mouseY);
    }

    private int bottom() {
        return top() + ROW * 10;
    }

    private void button(GuiGraphics g, int x, int y, String text, boolean on, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y);
        g.fill(x, y, x + COL, y + ROW, hover ? 0xF02C2C3E : 0xD0202030);
        if (on) g.fill(x, y, x + 3, y + ROW, Theme.color(y * 0.03f));
        g.drawString(font, text, x + 8, y + 5, on ? 0xFFFFFFFF : 0xFF9090A0, false);
    }

    private static boolean inside(double mx, double my, int x, int y) {
        return mx >= x && mx < x + COL && my >= y && my < y + ROW;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouseButton) {
        for (Module.Category category : Module.Category.values()) {
            int cx = left() + category.ordinal() * (COL + 8);
            int row = 1;
            for (Module m : Module.values()) {
                if (m.category != category) continue;
                if (inside(mx, my, cx, top() + row++ * ROW)) {
                    m.toggle();
                    return true;
                }
            }
        }
        if (inside(mx, my, left(), bottom())) {
            Config.get().theme = Theme.index() + 1;
            Config.save();
            return true;
        }
        if (inside(mx, my, left() + COL + 8, bottom())) {
            minecraft.setScreen(new HudEditorScreen());
            return true;
        }
        return super.mouseClicked(mx, my, mouseButton);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
