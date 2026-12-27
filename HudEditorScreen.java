package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Module;
import dev.aurora.Theme;
import dev.aurora.hud.Element;
import dev.aurora.hud.Hud;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Drag to move. Right click on empty space: module list. Right click on an element: size and
 * opacity sliders. Left click on empty space closes both.
 */
public final class HudEditorScreen extends Screen {
    private static final int LIST_W = 120, ROW = 15, PANEL_W = 140, PANEL_H = 66, TRACK = PANEL_W - 16;

    private Element dragged;
    private double grabX, grabY;

    private boolean listOpen;
    private int listX, listY;

    private Element selected;
    private int panelX, panelY;
    private int slider = -1; // 0 = size, 1 = opacity

    public HudEditorScreen() {
        super(Component.literal("Aurora HUD editor"));
    }

    private static List<Module> modules() {
        return Arrays.stream(Module.values())
                .filter(m -> m.category == Module.Category.HUD || Arrays.stream(Element.values()).anyMatch(e -> e.module == m))
                .toList();
    }

    private int listHeight() {
        return ROW * (modules().size() + 1);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Drag to move. Right click: options. ESC saves.", width / 2, 6, 0xFFFFFFFF);
        for (Element e : Element.values()) {
            if (!e.module.on()) continue;
            int x = e.x(width), y = e.y(height), w = e.scaledWidth(), h = e.scaledHeight();
            Hud.draw(g, minecraft, e, x, y, true);
            int c = Theme.alpha(Theme.color(e.ordinal()), e == selected ? 1f : 0.5f);
            g.fill(x - 1, y - 1, x + w + 1, y, c);
            g.fill(x - 1, y + h, x + w + 1, y + h + 1, c);
            g.fill(x - 1, y, x, y + h, c);
            g.fill(x + w, y, x + w + 1, y + h, c);
        }

        // Popups go above the HUD, including item icons.
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        if (listOpen) drawList(g, mouseX, mouseY);
        if (selected != null) drawPanel(g);
        g.pose().popPose();
    }

    private void drawList(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(listX, listY, listX + LIST_W, listY + listHeight(), 0xF0181824);
        g.fill(listX, listY + ROW - 1, listX + LIST_W, listY + ROW, Theme.color(0));
        g.drawCenteredString(font, "Modules", listX + LIST_W / 2, listY + 3, 0xFFFFFFFF);
        int y = listY + ROW;
        for (Module m : modules()) {
            if (inside(mouseX, mouseY, listX, y, LIST_W, ROW)) g.fill(listX, y, listX + LIST_W, y + ROW, 0xFF2C2C3E);
            if (m.on()) g.fill(listX, y, listX + 3, y + ROW, Theme.color(y * 0.03f));
            g.drawString(font, m.title, listX + 8, y + 4, m.on() ? 0xFFFFFFFF : 0xFF9090A0, false);
            y += ROW;
        }
    }

    private void drawPanel(GuiGraphics g) {
        g.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, 0xF0181824);
        g.fill(panelX, panelY, panelX + PANEL_W, panelY + 2, Theme.color(0));
        g.drawString(font, selected.module.title, panelX + 8, panelY + 6, 0xFFFFFFFF, false);
        drawSlider(g, panelY + 20, "Size: " + Math.round(selected.scale() * 100) + "%",
                (selected.scale() - 0.5f) / 1.5f);
        drawSlider(g, panelY + 43, "Opacity: " + Math.round(selected.opacity() * 100) + "%",
                (selected.opacity() - 0.15f) / 0.85f);
    }

    private void drawSlider(GuiGraphics g, int y, String label, float value) {
        g.drawString(font, label, panelX + 8, y, 0xFFB8B8C8, false);
        int x = panelX + 8, knob = x + Math.round(value * TRACK);
        g.fill(x, y + 13, x + TRACK, y + 15, 0xFF3A3A4A);
        g.fill(x, y + 13, knob, y + 15, Theme.color(1));
        g.fill(knob - 2, y + 10, knob + 2, y + 18, 0xFFFFFFFF);
    }

    private void slide(double mouseX) {
        float value = (float) Math.max(0, Math.min(1, (mouseX - panelX - 8) / TRACK));
        if (slider == 0) Config.get().scales.put(selected.name(), 0.5f + value * 1.5f);
        else Config.get().opacities.put(selected.name(), 0.15f + value * 0.85f);
    }

    private Element elementAt(double mx, double my) {
        Element[] all = Element.values();
        for (int i = all.length - 1; i >= 0; i--) { // topmost first
            Element e = all[i];
            if (e.module.on() && inside(mx, my, e.x(width), e.y(height), e.scaledWidth(), e.scaledHeight())) return e;
        }
        return null;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (selected != null && inside(mouseX, mouseY, panelX, panelY, PANEL_W, PANEL_H)) {
            if (button == 0 && mouseY >= panelY + 20) {
                slider = mouseY < panelY + 43 ? 0 : 1;
                slide(mouseX);
            }
            return true;
        }
        if (listOpen && inside(mouseX, mouseY, listX, listY, LIST_W, listHeight())) {
            int row = (int) (mouseY - listY) / ROW - 1;
            if (row >= 0 && row < modules().size()) modules().get(row).toggle();
            return true;
        }

        Element e = elementAt(mouseX, mouseY);
        listOpen = false;
        selected = null;
        if (button == 1) {
            if (e != null) {
                selected = e;
                // Right of the cursor, or left of it when there is no room.
                panelX = (int) mouseX + 8 + PANEL_W <= width ? (int) mouseX + 8 : (int) mouseX - 8 - PANEL_W;
                panelY = Math.max(0, Math.min(height - PANEL_H, (int) mouseY));
            } else {
                listOpen = true;
                listX = Math.max(0, Math.min(width - LIST_W, (int) mouseX));
                listY = Math.max(0, Math.min(height - listHeight(), (int) mouseY));
            }
        } else if (button == 0 && e != null) {
            dragged = e;
            grabX = mouseX - e.x(width);
            grabY = mouseY - e.y(height);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (slider >= 0 && selected != null) {
            slide(mouseX);
        } else if (dragged != null) {
            dragged.move((int) (mouseX - grabX), (int) (mouseY - grabY), width, height);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragged = null;
        slider = -1;
        Config.save();
        return super.mouseReleased(mouseX, mouseY, button);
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
