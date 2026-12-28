package dev.aurora.gui;

import dev.aurora.Config;
import dev.aurora.Module;
import dev.aurora.Theme;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

/** The menu as a tilted panel floating in the world. */
public final class Menu3DScreen extends Screen {
    private static final int W = 300, H = 170;
    private static final float SCALE = 0.0055f;

    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    private Module.Category category = Module.Category.COMBAT;

    private Vec3 center;
    private Quaternionf rotation;
    private Matrix4f panel, clipToWorld;
    private float mouseU = -1, mouseV = -1;

    private Menu3DScreen() {
        super(Component.literal("Aurora 3D"));
    }

    /** The 3D panel when enabled in Config, otherwise the flat menu. */
    public static Screen open() {
        return Config.get().gui3d ? new Menu3DScreen() : new MenuScreen();
    }

    public static void world(WorldRenderContext context) {
        if (Minecraft.getInstance().screen instanceof Menu3DScreen screen
                && context.consumers() != null && context.matrixStack() != null) {
            screen.draw(context);
        }
    }

    private void draw(WorldRenderContext context) {
        Vec3 camera = context.camera().getPosition();
        if (center == null) { // anchored where the player looks when it opens
            Vector3f forward = new Vector3f(0, 0, -1).rotate(context.camera().rotation());
            center = camera.add(forward.x() * 1.5, forward.y() * 1.5, forward.z() * 1.5);
            rotation = new Quaternionf(context.camera().rotation()).rotateY(-0.3f);
        }
        clipToWorld = new Matrix4f(context.projectionMatrix()).mul(context.positionMatrix()).invert();
        panel = new Matrix4f(context.matrixStack().last().pose())
                .translate((float) (center.x - camera.x), (float) (center.y - camera.y), (float) (center.z - camera.z))
                .rotate(rotation)
                .scale(SCALE, -SCALE, SCALE)
                .translate(-W / 2f, -H / 2f, 0);

        hits.clear();
        MultiBufferSource buffers = context.consumers();
        quad(buffers, 0, 0, W, H, 0, 0xF0121318);
        quad(buffers, 0, 0, W, 2, 0.4f, Theme.color(0));
        text(buffers, "AURORA Visuals", 8, 8, 0xFFFFFFFF);
        button(buffers, W - 22, 5, 16, 14, "X", false, this::onClose);

        int x = 8;
        for (Module.Category c : Module.Category.values()) {
            if (c == Module.Category.HUD) continue;
            button(buffers, x, 24, 52, 14, c.name(), c == category, () -> category = c);
            x += 54;
        }
        button(buffers, x + 4, 24, 30, 14, "HUD", false, () -> minecraft.setScreen(new HudEditorScreen()));
        button(buffers, x + 36, 24, 32, 14, "Config", false, () -> minecraft.setScreen(MenuScreen.configTab()));

        int i = 0;
        for (Module m : Module.values()) {
            if (m.category != category || HudEditorScreen.modules().contains(m)) continue;
            int mx = 8 + i % 2 * 143, my = 45 + i / 2 * 19;
            quad(buffers, mx, my, 141, 17, 0.4f, inside(mx, my, 141, 17) ? 0xFF2A2C38 : 0xFF1B1D25);
            text(buffers, m.title, mx + 5, my + 5, m.on() ? 0xFFFFFFFF : 0xFF8A8A9A);
            int sx = mx + 118;
            quad(buffers, sx, my + 4, 18, 9, 0.8f, m.on() ? Theme.color(i * 0.3f) : 0xFF3A3C48);
            quad(buffers, m.on() ? sx + 10 : sx + 1, my + 5, 7, 7, 1.2f, 0xFFFFFFFF);
            hits.add(new Hit(mx, my, 141, 17, m::toggle));
            i++;
        }

        button(buffers, 8, H - 20, 110, 14, "Motyw: " + Theme.NAMES[Theme.index()], false, () -> {
            Config.get().theme = Theme.index() + 1;
            Config.save();
        });
        button(buffers, W - 78, H - 20, 70, 14, "Menu 2D", false, () -> {
            Config.get().gui3d = false;
            Config.save();
            minecraft.setScreen(new MenuScreen());
        });
        if (mouseU >= 0 && mouseU < W && mouseV >= 0 && mouseV < H) {
            quad(buffers, mouseU - 1.5f, mouseV - 1.5f, 3, 3, 2f, 0xFFFFFFFF);
        }
    }

    private void button(MultiBufferSource buffers, int x, int y, int w, int h, String label, boolean on, Runnable action) {
        quad(buffers, x, y, w, h, 0.4f, inside(x, y, w, h) ? 0xFF2A2C38 : 0xFF1B1D25);
        if (on) quad(buffers, x, y + h - 1, w, 1, 0.8f, Theme.color(1));
        text(buffers, font.plainSubstrByWidth(label, w - 2), x + (w - Math.min(w - 2, font.width(label))) / 2, y + 3, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, action));
    }

    private void quad(MultiBufferSource buffers, float x, float y, float w, float h, float z, int color) {
        VertexConsumer v = buffers.getBuffer(RenderType.debugQuads());
        v.addVertex(panel, x, y, z).setColor(color);
        v.addVertex(panel, x, y + h, z).setColor(color);
        v.addVertex(panel, x + w, y + h, z).setColor(color);
        v.addVertex(panel, x + w, y, z).setColor(color);
    }

    private void text(MultiBufferSource buffers, String label, int x, int y, int color) {
        Matrix4f front = new Matrix4f(panel).translate(0, 0, 1.6f);
        font.drawInBatch(label, x, y, color, false, front, buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
    }

    private boolean inside(int x, int y, int w, int h) {
        return mouseU >= x && mouseU < x + w && mouseV >= y && mouseV < y + h;
    }

    /** Casts a ray from the mouse onto the panel and stores the hit in panel pixels. */
    private void aim(double mouseX, double mouseY) {
        if (panel == null) return;
        float x = (float) (mouseX / width * 2 - 1), y = (float) (1 - mouseY / height * 2);
        Matrix4f toPanel = new Matrix4f(panel).invert();
        Vector3f near = local(toPanel, x, y, -1), far = local(toPanel, x, y, 0.5f);
        float t = near.z / (near.z - far.z);
        mouseU = near.x + (far.x - near.x) * t;
        mouseV = near.y + (far.y - near.y) * t;
    }

    private Vector3f local(Matrix4f toPanel, float x, float y, float depth) {
        Vector4f p = new Vector4f(x, y, depth, 1).mul(clipToWorld);
        p.div(p.w);
        p.mul(toPanel);
        return new Vector3f(p.x, p.y, p.z);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        aim(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        aim(mouseX, mouseY);
        if (button == 0) {
            for (Hit h : List.copyOf(hits)) {
                if (inside(h.x, h.y, h.w, h.h)) {
                    h.action.run();
                    return true;
                }
            }
        }
        return true;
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
