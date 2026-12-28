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
    private static final int LIST_W = 120, ROW = 15, PANEL_W = 140, PANEL_H = 178, TRACK = PANEL_W - 16;

    private Element dragged;
    private double grabX, grabY;

    private boolean listOpen;
    private int listX, listY;

    private Element selected;
    private int panelX, panelY;
    private int slider = -1; // 0 = size, 1 = colour square, 2 = hue, 3 = opacity
    private boolean editText;
    private final float[] hsb = new float[3];

    public HudEditorScreen() {
        super(Component.literal("Aurora HUD editor"));
    }

    static List<Module> modules() {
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
        g.drawCenteredString(font, "Przeciagnij. PPM na element: opcje. PPM na puste: lista modow. ESC: wroc.", width / 2, 6, 0xFFFFFFFF);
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

    private java.util.Map<String, Integer> colors() {
        return editText ? Config.get().textColors : Config.get().bgColors;
    }

    private float alpha() {
        return editText ? Config.get().textAlphas.getOrDefault(selected.name(), 1f)
                : Config.get().bgAlphas.getOrDefault(selected.name(), 0.63f);
    }

    private void readColor() {
        int c = colors().getOrDefault(selected.name(), 0);
        if (c == 0) c = editText ? 0xFFFFFF : 0x101018;
        java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, hsb);
    }

    private void drawPanel(GuiGraphics g) {
        int x = panelX + 8, y = panelY;
        g.fill(panelX, y, panelX + PANEL_W, y + PANEL_H, 0xF0181824);
        g.fill(panelX, y, panelX + PANEL_W, y + 2, Theme.color(0));
        g.drawString(font, selected.module.title, x, y + 6, 0xFFFFFFFF, false);
        drawSlider(g, y + 20, "Rozmiar: " + Math.round(selected.scale() * 100) + "%", (selected.scale() - 0.5f) / 1.5f);
        tab(g, x, y + 43, "Tekst", editText);
        tab(g, x + 64, y + 43, "Tlo", !editText);
        for (int i = 0; i < TRACK; i += 2) {
            float f = i / (float) (TRACK - 2);
            g.fillGradient(x + i, y + 60, x + i + 2, y + 116, 0xFF000000 | java.awt.Color.HSBtoRGB(hsb[0], f, 1), 0xFF000000);
            g.fill(x + i, y + 120, x + i + 2, y + 128, 0xFF000000 | java.awt.Color.HSBtoRGB(f, 1, 1));
        }
        int dotX = x + Math.round(hsb[1] * (TRACK - 1)), dotY = y + 60 + Math.round((1 - hsb[2]) * 55);
        g.fill(dotX - 3, dotY - 3, dotX + 4, dotY + 4, 0xFFFFFFFF);
        g.fill(dotX - 2, dotY - 2, dotX + 3, dotY + 3, 0xFF000000 | java.awt.Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]));
        int hueX = x + Math.round(hsb[0] * (TRACK - 1));
        g.fill(hueX - 1, y + 118, hueX + 2, y + 130, 0xFFFFFFFF);
        drawSlider(g, y + 134, (editText ? "Krycie tekstu: " : "Krycie tla: ") + Math.round(alpha() * 100) + "%", alpha());
        g.drawCenteredString(font, "Domyslny kolor", panelX + PANEL_W / 2, y + 163, 0xFFB8B8C8);
    }

    private void tab(GuiGraphics g, int x, int y, String label, boolean on) {
        g.fill(x, y, x + 60, y + 13, on ? 0xFF2C2C3E : 0xFF20202C);
        if (on) g.fill(x, y + 12, x + 60, y + 13, Theme.color(1));
        g.drawCenteredString(font, label, x + 30, y + 3, 0xFFFFFFFF);
    }

    private void panelClick(double mx, double my) {
        double y = my - panelY;
        slider = -1;
        if (y >= 20 && y < 40) slider = 0;
        else if (y >= 43 && y < 57) {
            editText = mx < panelX + 70;
            readColor();
        } else if (y >= 60 && y < 116) slider = 1;
        else if (y >= 118 && y < 130) slider = 2;
        else if (y >= 134 && y < 154) slider = 3;
        else if (y >= 160) {
            colors().remove(selected.name());
            readColor();
        }
        if (slider >= 0) slide(mx, my);
    }

    private void drawSlider(GuiGraphics g, int y, String label, float value) {
        g.drawString(font, label, panelX + 8, y, 0xFFB8B8C8, false);
        int x = panelX + 8, knob = x + Math.round(value * TRACK);
        g.fill(x, y + 13, x + TRACK, y + 15, 0xFF3A3A4A);
        g.fill(x, y + 13, knob, y + 15, Theme.color(1));
        g.fill(knob - 2, y + 10, knob + 2, y + 18, 0xFFFFFFFF);
    }

    private void slide(double mouseX, double mouseY) {
        float value = (float) Math.max(0, Math.min(1, (mouseX - panelX - 8) / TRACK));
        if (slider == 0) {
            Config.get().scales.put(selected.name(), 0.5f + value * 1.5f);
        } else if (slider == 3) {
            if (editText) Config.get().textAlphas.put(selected.name(), Math.max(0.1f, value));
            else Config.get().bgAlphas.put(selected.name(), value);
        } else {
            if (slider == 1) {
                hsb[1] = value;
                hsb[2] = 1 - (float) Math.max(0, Math.min(1, (mouseY - panelY - 60) / 55));
            } else {
                hsb[0] = Math.min(value, 0.999f);
            }
            colors().put(selected.name(), 0xFF000000 | java.awt.Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]));
        }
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
            if (button == 0) panelClick(mouseX, mouseY);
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
                editText = false;
                readColor();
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
            slide(mouseX, mouseY);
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
    public void onClose() {
        minecraft.setScreen(new MenuScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
