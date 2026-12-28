package dev.aurora.hud;

import dev.aurora.Module;
import dev.aurora.Theme;
import dev.aurora.fx.Effects;
import dev.aurora.gui.HudEditorScreen;
import dev.aurora.lyrics.Lyrics;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class Hud {
    private static final Deque<Long> LEFT = new ArrayDeque<>();
    private static final Deque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;
    private static float healthShown = 1f;

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        countClicks(mc);
        // The editor draws the elements itself; drawing them twice would spoil the opacity preview.
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditorScreen) return;

        int w = g.guiWidth(), h = g.guiHeight();
        for (Element e : Element.values()) {
            if (e.module.on()) draw(g, mc, e, e.x(w), e.y(h), false);
        }
        if (Module.CROSSHAIR.on() && mc.options.getCameraType().isFirstPerson()) {
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24;
                int x = w / 2 + (int) Math.round(Math.cos(a) * 7);
                int y = h / 2 + (int) Math.round(Math.sin(a) * 7);
                g.fill(x, y, x + 1, y + 1, Theme.color(i * 0.26f));
            }
        }
    }

    /** Polled every frame so fast clicks are not lost between ticks. */
    private static void countClicks(Minecraft mc) {
        long window = mc.getWindow().getWindow();
        long now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftDown && mc.screen == null) LEFT.add(now);
        if (r && !rightDown && mc.screen == null) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.removeFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.removeFirst();
    }

    /** @param preview true in the HUD editor, where empty elements show sample content. */
    public static void draw(GuiGraphics g, Minecraft mc, Element e, int left, int top, boolean preview) {
        opacity = 1f; // transparency is set separately for text and background
        current = e;
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(e.scale(), e.scale(), 1);
        content(g, mc, e, 0, 0, preview);
        g.pose().popPose();
        opacity = 1f;
    }

    private static float opacity = 1f;
    private static Element current = Element.WATERMARK;

    private static int text(int fallback) {
        var config = dev.aurora.Config.get();
        int c = config.textColors.getOrDefault(current.name(), 0);
        int color = c == 0 ? fallback : 0xFF000000 | c;
        int a = Math.round((color >>> 24) * config.textAlphas.getOrDefault(current.name(), 1f));
        return Math.max(4, a) << 24 | color & 0xFFFFFF;
    }

    private static int background() {
        var config = dev.aurora.Config.get();
        int c = config.bgColors.getOrDefault(current.name(), 0);
        return Theme.alpha(c == 0 ? 0x101018 : c, config.bgAlphas.getOrDefault(current.name(), 0.63f));
    }

    /** Applies the element's opacity to a colour. */
    private static int fade(int color) {
        if (color >>> 24 == 0) return 0;
        int a = Math.max(4, Math.round((color >>> 24) * opacity));
        return a << 24 | color & 0xFFFFFF;
    }

    private static void content(GuiGraphics g, Minecraft mc, Element e, int x, int y, boolean preview) {
        Font font = mc.font;
        LocalPlayer p = mc.player;
        if (p == null) return;
        switch (e) {
            case WATERMARK -> label(g, font, x, y, "✦ Aurora Visuals");
            case INFO -> {
                PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
                label(g, font, x, y, mc.getFps() + " FPS  |  " + (info == null ? 0 : info.getLatency()) + " ms");
            }
            case KEYSTROKES -> {
                key(g, font, x + 23, y, 20, "W", mc.options.keyUp.isDown());
                key(g, font, x, y + 23, 20, "A", mc.options.keyLeft.isDown());
                key(g, font, x + 23, y + 23, 20, "S", mc.options.keyDown.isDown());
                key(g, font, x + 46, y + 23, 20, "D", mc.options.keyRight.isDown());
                key(g, font, x, y + 46, 31, LEFT.size() + " L", leftDown);
                key(g, font, x + 35, y + 46, 31, RIGHT.size() + " R", rightDown);
            }
            case ARMOR -> armor(g, font, p, x, y, preview);
            case EFFECTS -> effects(g, font, p, x, y, preview);
            case TARGET -> target(g, mc, x, y, preview);
            case COMBO -> {
                if (Effects.combo > 1 || preview) {
                    label(g, font, x, y, "Combo x" + (preview ? 5 : Effects.combo));
                }
            }
            case LYRICS -> lyrics(g, font, x, y, preview);
            case INVENTORY -> {
                panel(g, x, y, 166, 58);
                for (int slot = 9; slot < 36; slot++) {
                    ItemStack stack = p.getInventory().getItem(slot);
                    int sx = x + 2 + (slot - 9) % 9 * 18, sy = y + 2 + (slot - 9) / 9 * 18;
                    g.renderItem(stack, sx, sy);
                    g.renderItemDecorations(font, stack, sx, sy);
                }
            }
            case COORDS -> label(g, font, x, y, "XYZ " + p.blockPosition().getX() + " " + p.blockPosition().getY() + " " + p.blockPosition().getZ());
            case TOTEMS -> {
                int count = 0;
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                    ItemStack stack = p.getInventory().getItem(i);
                    if (stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) count += stack.getCount();
                }
                if (count > 0 || preview) {
                    g.renderItem(new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), x + 2, y + 2);
                    g.drawString(font, "x" + count, x + 22, y + 6, fade(text(0xFFFFFFFF)), true);
                }
            }
            // Right aligned, so it sits flush in the corner.
            case TPS -> label(g, font, x + e.width - font.width(Tps.text()) - 12, y, Tps.text());
        }
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, fade(background()));
        g.fill(x, y + 1, x + 1, y + h - 1, fade(background()));
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, fade(background()));
    }

    private static void label(GuiGraphics g, Font font, int x, int y, String text) {
        int w = font.width(text) + 12;
        panel(g, x, y, w, 16);
        g.fill(x + 2, y + 3, x + 4, y + 13, fade(Theme.color(0)));
        g.drawString(font, text, x + 7, y + 4, fade(text(0xFFFFFFFF)), true);
    }

    private static void key(GuiGraphics g, Font font, int x, int y, int w, String text, boolean down) {
        g.fill(x, y, x + w, y + 20, fade(down ? Theme.alpha(Theme.color(x * 0.02f), 0.85f) : background()));
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + 6, fade(text(0xFFFFFFFF)), true);
    }

    private static void armor(GuiGraphics g, Font font, LocalPlayer p, int x, int y, boolean preview) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        boolean any = false;
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = p.getItemBySlot(slots[i]);
            if (stack.isEmpty()) continue;
            any = true;
            g.renderItem(stack, x + i * 20 + 2, y + 2);
            g.renderItemDecorations(font, stack, x + i * 20 + 2, y + 2);
        }
        if (!any && preview) label(g, font, x, y, "Armor");
    }

    private static void effects(GuiGraphics g, Font font, LocalPlayer p, int x, int y, boolean preview) {
        int row = 0;
        for (MobEffectInstance effect : p.getActiveEffects()) {
            if (row >= 4) break;
            int sec = effect.getDuration() / 20;
            String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
            String name = effect.getEffect().value().getDisplayName().getString();
            label(g, font, x, y + row++ * 18, name + " " + (effect.getAmplifier() + 1) + "  " + time);
        }
        if (row == 0 && preview) label(g, font, x, y, "Speed 2  1:30");
    }

    /** Shows only an entity you attacked or are aiming at. */
    private static void target(GuiGraphics g, Minecraft mc, int x, int y, boolean preview) {
        LivingEntity t = Effects.target;
        if (t == null && mc.crosshairPickEntity instanceof LivingEntity aimed && !aimed.isInvisible()) t = aimed;
        if (t == null && !preview) return;

        String name = t == null ? "Steve" : t.getName().getString();
        float health = t == null ? 14 : t.getHealth();
        float max = t == null ? 20 : Math.max(1, t.getMaxHealth());
        healthShown += (Math.min(1, health / max) - healthShown) * 0.12f;

        panel(g, x, y, 140, 40);
        g.drawString(mc.font, mc.font.plainSubstrByWidth(name, 128), x + 6, y + 6, fade(text(0xFFFFFFFF)), true);
        g.drawString(mc.font, String.format("%.1f HP", health), x + 6, y + 18, fade(text(0xFFB8B8C8)), true);
        g.fill(x + 6, y + 31, x + 134, y + 35, fade(0xFF2A2A36));
        int filled = Math.round(128 * healthShown);
        for (int i = 0; i < filled; i++) {
            g.fill(x + 6 + i, y + 31, x + 7 + i, y + 35, fade(Theme.color(i * 0.03f)));
        }
    }

    private static float scroll;

    /** Karaoke-style view: the active line glows and the list slides smoothly. */
    private static void lyrics(GuiGraphics g, Font font, int x, int y, boolean preview) {
        List<Lyrics.Line> lines = Lyrics.lines();
        if (lines.isEmpty()) {
            if (preview || !Lyrics.title().isEmpty()) {
                label(g, font, x, y, font.plainSubstrByWidth("♪ " + (preview ? "Lyrics flow" : Lyrics.title()), 200));
            }
            return;
        }
        long pos = Lyrics.position();
        int current = -1;
        while (current + 1 < lines.size() && lines.get(current + 1).time() <= pos) current++;

        int focus = Math.max(current, 0);
        if (Math.abs(focus - scroll) > 4) scroll = focus;
        scroll += (focus - scroll) * 0.08f;

        panel(g, x, y, 220, 76);
        g.drawString(font, font.plainSubstrByWidth("♪ " + Lyrics.title(), 208), x + 6, y + 5, fade(text(Theme.color(0))), true);
        for (int i = Math.max(0, focus - 3); i < Math.min(lines.size(), focus + 4); i++) {
            float offset = i - scroll;
            int ly = y + 40 + Math.round(offset * 15);
            if (ly < y + 16 || ly > y + 66) continue; // outside the panel
            String text = font.plainSubstrByWidth(lines.get(i).text(), 208);
            int color = i == current ? Theme.color(1)
                    : Theme.alpha(0xFFFFFF, Math.max(0.15f, 0.6f - Math.abs(offset) * 0.2f));
            g.drawString(font, text, x + 110 - font.width(text) / 2, ly, fade(text(color)), i == current);
        }
    }
}
