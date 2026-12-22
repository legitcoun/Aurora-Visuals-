package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Theme;
import dev.aurora.hud.Element;
import dev.aurora.hud.Hud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HudEditorScreen extends Screen {
    private Element dragged;
    private double grabX, grabY;

    public HudEditorScreen() {
        super(Component.literal("Aurora HUD editor"));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Drag elements. ESC saves.", width / 2, 6, 0xFFFFFFFF);
        for (Element e : Element.values()) {
            if (!e.module.on()) continue;
            int x = e.x(width), y = e.y(height);
            int c = Theme.alpha(Theme.color(e.ordinal()), 0.8f);
            g.fill(x - 1, y - 1, x + e.width + 1, y, c);
            g.fill(x - 1, y + e.height, x + e.width + 1, y + e.height + 1, c);
            g.fill(x - 1, y, x, y + e.height, c);
            g.fill(x + e.width, y, x + e.width + 1, y + e.height, c);
            Hud.draw(g, minecraft, e, x, y, true);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Element e : Element.values()) {
            int x = e.x(width), y = e.y(height);
            if (e.module.on() && mouseX >= x && mouseX < x + e.width
                    && mouseY >= y && mouseY < y + e.height) {
                dragged = e;
                grabX = mouseX - x;
                grabY = mouseY - y;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragged == null) return super.mouseDragged(mouseX, mouseY, button, dx, dy);
        dragged.move((int) (mouseX - grabX), (int) (mouseY - grabY), width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragged = null;
        Config.save();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
