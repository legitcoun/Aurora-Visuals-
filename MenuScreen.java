package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Module;
import dev.aurora.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen {
    private static final int COL = 118, ROW = 18, EDIT_W = 140, EDIT_H = 24;
    private final long opened = System.currentTimeMillis();
    private Module.Category dragged;
    private int grabX, grabY;

    public MenuScreen() {
        super(Component.literal("Aurora Visuals"));
    }

    private int left() {
        return width / 2 - (COL * 3 + 16) / 2;
    }

    private int top() {
        return Math.max(30, height / 2 - 100);
    }

    private int bottom() {
        return Math.min(height - EDIT_H - 2, top() + ROW * 10 + 6);
    }

    /** Top-left corner of a category panel: where the user left it, or the default. */
    private int[] panel(Module.Category c) {
        int[] saved = Config.get().panels.get(c.name());
        int x = saved != null ? saved[0] : left() + (c.ordinal() - 1) * (COL + 8);
        int y = saved != null ? saved[1] : top();
        return new int[] {Math.max(0, Math.min(width - COL, x)), Math.max(0, Math.min(height - ROW, y))};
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

        g.drawCenteredString(font, "✦ AURORA VISUALS ✦", width / 2, top() - 18 + slide, Theme.color(0));
        for (Module.Category category : Module.Category.values()) {
            if (category == Module.Category.HUD) continue; // managed in the HUD editor
            int[] p = panel(category);
            int x = p[0], y = p[1] + slide;
            g.fill(x, y, x + COL, y + ROW, 0xF0181824);
            g.fill(x, y + ROW - 2, x + COL, y + ROW, Theme.color(category.ordinal()));
            g.drawCenteredString(font, category.name(), x + COL / 2, y + 4, 0xFFFFFFFF);
            int row = 1;
            for (Module m : Module.values()) {
                if (m.category != category) continue;
                button(g, x, y + row++ * ROW, COL, ROW, m.title, m.on(), mouseX, mouseY);
            }
        }
        button(g, left(), bottom() + slide, COL, ROW, "Theme: " + Theme.NAMES[Theme.index()], false, mouseX, mouseY);
        button(g, left() + COL + 8, bottom() + slide, EDIT_W, EDIT_H, "Edit HUD", true, mouseX, mouseY);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, boolean on, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, hover ? 0xF02C2C3E : 0xD0202030);
        if (on) g.fill(x, y, x + 3, y + h, Theme.color(y * 0.03f));
        g.drawString(font, text, x + 8, y + (h - 8) / 2, on ? 0xFFFFFFFF : 0xFF9090A0, false);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int mouseButton) {
        if (mouseButton != 0) return super.mouseClicked(mx, my, mouseButton);
        // Last drawn panel is on top, so test in reverse order.
        Module.Category[] categories = Module.Category.values();
        for (int i = categories.length - 1; i >= 0; i--) {
            if (categories[i] == Module.Category.HUD) continue;
            int[] p = panel(categories[i]);
            if (inside(mx, my, p[0], p[1], COL, ROW)) {
                dragged = categories[i];
                grabX = (int) mx - p[0];
                grabY = (int) my - p[1];
                return true;
            }
            int row = 1;
            for (Module m : Module.values()) {
                if (m.category != categories[i]) continue;
                if (inside(mx, my, p[0], p[1] + row++ * ROW, COL, ROW)) {
                    m.toggle();
                    return true;
                }
            }
        }
        if (inside(mx, my, left(), bottom(), COL, ROW)) {
            Config.get().theme = Theme.index() + 1;
            Config.save();
            return true;
        }
        if (inside(mx, my, left() + COL + 8, bottom(), EDIT_W, EDIT_H)) {
            minecraft.setScreen(new HudEditorScreen());
            return true;
        }
        return super.mouseClicked(mx, my, mouseButton);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged == null) return super.mouseDragged(mx, my, button, dx, dy);
        Config.get().panels.put(dragged.name(), new int[] {(int) mx - grabX, (int) my - grabY});
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragged != null) {
            dragged = null;
            Config.save();
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
