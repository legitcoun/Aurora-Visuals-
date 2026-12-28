package dev.aurora.fx;

import dev.aurora.Module;
import dev.aurora.Theme;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Screen overlays, star orbit, halo, hit feedback and toggle sprint. */
public final class Extras {
    private record Number(String text, long born, int dx) {}

    private static final List<Number> NUMBERS = new ArrayList<>();
    private static LivingEntity watched;
    private static float watchedHealth;
    private static boolean sprintHeld;

    private static LivingEntity victim;
    private static int tung = -1;

    public static void attack() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && Module.HIT_SOUND.on()) p.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35f, 1.7f);
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null) {
            NUMBERS.clear();
            watched = null;
            return;
        }
        long now = System.currentTimeMillis();
        LivingEntity t = Effects.target;

        if (t != null && !t.isDeadOrDying()) victim = t;
        if (victim != null && victim.isDeadOrDying()) {
            if (Module.KILL_SOUND.on() && now - Effects.lastHit < 3000) tung = 0;
            victim = null;
        }
        // Our own "tung tung tung": three drum hits, five ticks apart.
        if (tung >= 0) {
            if (tung % 5 == 0) {
                float pitch = tung == 10 ? 0.6f : 0.8f;
                mc.player.playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1f, pitch);
                mc.player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 1f, pitch);
            }
            tung = tung >= 10 ? -1 : tung + 1;
        }
        if (t != null && t == watched && t.getHealth() < watchedHealth) {
            NUMBERS.add(new Number(String.format("-%.1f", watchedHealth - t.getHealth()), now, (int) (Math.random() * 50) - 25));
        }
        watched = t;
        if (t != null) watchedHealth = t.getHealth();
        NUMBERS.removeIf(n -> now - n.born() > 900);

        // Vanilla "toggle sprint" already handles this, so leave the key alone then.
        if (!mc.options.toggleSprint().get()) {
            if (Module.TOGGLE_SPRINT.on()) {
                mc.options.keySprint.setDown(true);
                sprintHeld = true;
            } else if (sprintHeld) {
                mc.options.keySprint.setDown(false);
                sprintHeld = false;
            }
        }
    }

    public static void screen(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight();
        long now = System.currentTimeMillis();
        double time = now / 1000.0;

        if (Module.SCREEN_STARS.on()) {
            for (int i = 0; i < 45; i++) {
                int x = (int) (frac(i * 0.618034) * w);
                int y = (int) (frac(i * 0.754877 + time * (0.008 + frac(i * 0.37) * 0.02)) * h);
                float glow = (float) Math.max(0, Math.sin(time * (1 + frac(i * 0.21) * 2) + i));
                if (glow < 0.08f) continue;
                int s = 1 + (int) (glow * (i % 3 + 1));
                int c = Theme.alpha(Theme.color(i * 0.4f), glow * 0.75f);
                g.fill(x - s, y, x + s + 1, y + 1, c);
                g.fill(x, y - s, x + 1, y, c);
                g.fill(x, y + 1, x + 1, y + s + 1, c);
            }
        }
        if (Module.SNOW.on()) {
            for (int i = 0; i < 70; i++) {
                int x = (int) (frac(i * 0.618034 + Math.sin(time * 0.6 + i) * 0.01) * w);
                int y = (int) (frac(i * 0.414214 + time * (0.04 + frac(i * 0.29) * 0.06)) * h);
                int s = i % 5 == 0 ? 2 : 1;
                g.fill(x, y, x + s, y + s, 0x90FFFFFF);
            }
        }
        if (Module.HIT_MARKER.on() && now - Effects.lastHit < 250) {
            int c = Theme.alpha(0xFFFFFF, 1 - (now - Effects.lastHit) / 250f * 0.8f);
            for (int i = 3; i < 7; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        int x = w / 2 + sx * i, y = h / 2 + sy * i;
                        g.fill(x, y, x + 1, y + 1, c);
                    }
                }
            }
        }
        if (Module.DAMAGE_NUMBERS.on()) {
            for (Number n : NUMBERS) {
                float t = (now - n.born()) / 900f;
                g.drawString(mc.font, n.text(), w / 2 + 12 + n.dx(), h / 2 - 10 - (int) (t * 25),
                        Theme.alpha(Theme.color(n.dx()), Math.max(0.05f, 1 - t)), true);
            }
        }
    }

    public static void outline(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (!Module.BLOCK_OUTLINE.on() || mc.level == null || context.consumers() == null || context.matrixStack() == null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var shape = mc.level.getBlockState(hit.getBlockPos()).getShape(mc.level, hit.getBlockPos());
        if (shape.isEmpty()) return;
        AABB b = shape.bounds().move(hit.getBlockPos()).inflate(0.003);
        Draw d = new Draw(context.consumers().getBuffer(RenderType.debugQuads()),
                context.matrixStack().last().pose(), context.camera().getPosition());
        int a = Theme.alpha(Theme.color(0), 0.35f), c = Theme.alpha(Theme.color(2), 0.12f);
        double x = b.minX, y = b.minY, z = b.minZ, X = b.maxX, Y = b.maxY, Z = b.maxZ;
        face(d, a, c, new Vec3(x, Y, z), new Vec3(X, Y, z), new Vec3(X, Y, Z), new Vec3(x, Y, Z));
        face(d, a, c, new Vec3(x, y, z), new Vec3(X, y, z), new Vec3(X, y, Z), new Vec3(x, y, Z));
        face(d, a, c, new Vec3(x, y, z), new Vec3(X, y, z), new Vec3(X, Y, z), new Vec3(x, Y, z));
        face(d, a, c, new Vec3(x, y, Z), new Vec3(X, y, Z), new Vec3(X, Y, Z), new Vec3(x, Y, Z));
        face(d, a, c, new Vec3(x, y, z), new Vec3(x, y, Z), new Vec3(x, Y, Z), new Vec3(x, Y, z));
        face(d, a, c, new Vec3(X, y, z), new Vec3(X, y, Z), new Vec3(X, Y, Z), new Vec3(X, Y, z));
    }

    private static void face(Draw d, int a, int c, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4) {
        d.quad(p1, a, p2, c, p3, a, p4, c);
    }

    public static void world(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || context.consumers() == null || context.matrixStack() == null) return;
        // Hidden in first person so nothing covers the view.
        if (mc.options.getCameraType().isFirstPerson() || p.isInvisible()) return;
        if (!Module.STAR_ORBIT.on() && !Module.HALO.on()) return;

        Draw d = new Draw(context.consumers().getBuffer(RenderType.debugQuads()),
                context.matrixStack().last().pose(), context.camera().getPosition());
        Vector3f r = new Vector3f(1, 0, 0).rotate(context.camera().rotation());
        Vector3f u = new Vector3f(0, 1, 0).rotate(context.camera().rotation());
        Vec3 right = new Vec3(r.x(), r.y(), r.z()), up = new Vec3(u.x(), u.y(), u.z());
        Vec3 feet = p.getPosition(context.tickCounter().getGameTimeDeltaPartialTick(false));
        double time = System.currentTimeMillis() / 1000.0;

        if (Module.STAR_ORBIT.on()) {
            for (int i = 0; i < 6; i++) {
                double a = time * 1.6 + Math.PI * 2 * i / 6;
                Vec3 at = feet.add(Math.cos(a) * 0.9, 1.0 + Math.sin(time * 2 + i) * 0.45, Math.sin(a) * 0.9);
                star(d, at, right, up, 0.14, Theme.color(i));
                d.glow(at, right, up, 0.12, Theme.color(i), 0.45f);
            }
        }
        if (Module.HALO.on()) {
            Vec3 center = feet.add(0, p.getBbHeight() + 0.35 + Math.sin(time * 2) * 0.03, 0);
            Vec3 x = new Vec3(1, 0, 0), z = new Vec3(0, 0, 1);
            d.ring(center, x, z, 0.2, 0.3, 0, 0.8f);
            d.ring(center, x, z, 0.3, 0.34, 1, 1);
        }
    }

    /** Four-pointed star facing the camera. */
    private static void star(Draw d, Vec3 c, Vec3 right, Vec3 up, double size, int color) {
        int tip = Theme.alpha(color, 0.3f);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            Vec3 point = c.add(right.scale(Math.cos(a) * size)).add(up.scale(Math.sin(a) * size));
            Vec3 left = c.add(right.scale(Math.cos(a + 0.79) * size * 0.25)).add(up.scale(Math.sin(a + 0.79) * size * 0.25));
            Vec3 other = c.add(right.scale(Math.cos(a - 0.79) * size * 0.25)).add(up.scale(Math.sin(a - 0.79) * size * 0.25));
            d.quad(c, 0xFFFFFFFF, other, color, point, tip, left, color);
        }
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }
}
