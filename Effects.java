package dev.aurora.fx;

import dev.aurora.Module;
import dev.aurora.Theme;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** World effects drawn on this client only. Depth tested, so nothing shows through walls. */
public final class Effects {
    private record Circle(Vec3 pos, long born, double size) {}
    private record Spark(Vec3 pos, Vec3 velocity, long born, long life, float color) {}
    private record Bubble(Vec3 pos, long born) {}
    private record Point(Vec3 pos, long born) {}
    private record Firefly(Vec3 pos, long born, long life, double phase) {}

    private static final List<Circle> CIRCLES = new ArrayList<>();
    private static final List<Spark> SPARKS = new ArrayList<>();
    private static final List<Bubble> BUBBLES = new ArrayList<>();
    private static final List<Point> TRAIL = new ArrayList<>();
    private static final List<Firefly> FIREFLIES = new ArrayList<>();
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1), Y = new Vec3(0, 1, 0);
    private static final long CIRCLE_MS = 800, BUBBLE_MS = 500, TRAIL_MS = 700;

    private static boolean wasOnGround = true;
    private static int lastHurtTime;
    public static LivingEntity target;
    public static long lastHit;
    public static int combo;

    public static void attack(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return;
        if (living != target) combo = 0;
        target = living;
        combo++;
        lastHit = System.currentTimeMillis();

        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        Vec3 center = living.position().add(0, living.getBbHeight() * 0.65, 0);
        Vec3 front = center.add(p.getEyePosition().subtract(center).normalize().scale(living.getBbWidth() * 0.7));
        if (Module.HIT_BUBBLES.on()) BUBBLES.add(new Bubble(front, lastHit));
        if (Module.HIT_PARTICLES.on()) burst(front, 22, 3.0);
    }

    private static void burst(Vec3 at, int count, double speed) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            Vec3 velocity = new Vec3(rand(1), rand(1) + 0.3, rand(1)).scale(speed);
            SPARKS.add(new Spark(at, velocity, now, 600 + (long) (Math.random() * 400), i * 0.3f));
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            target = null;
            combo = 0;
            CIRCLES.clear();
            SPARKS.clear();
            BUBBLES.clear();
            TRAIL.clear();
            FIREFLIES.clear();
            return;
        }
        if (mc.isPaused()) return;
        long now = System.currentTimeMillis();

        // Combo resets when we take damage or stop hitting.
        if (p.hurtTime > lastHurtTime) combo = 0;
        lastHurtTime = p.hurtTime;
        long since = now - lastHit;
        if (since > 3000) combo = 0;

        if (target != null && target.isDeadOrDying() && since < 2000) {
            if (Module.KILL_EFFECT.on()) {
                burst(target.position().add(0, 1, 0), 60, 4.5);
                for (int i = 0; i < 3; i++) {
                    CIRCLES.add(new Circle(target.position().add(0, 0.05 + i * 0.6, 0), now + i * 120L, 1.8));
                }
            }
            target = null;
        } else if (target != null && (since > 5000 || target.isRemoved())) {
            target = null;
        }

        boolean onGround = p.onGround();
        if (Module.JUMP_CIRCLE.on()) {
            if (wasOnGround && !onGround && p.getY() > p.yo) {
                CIRCLES.add(new Circle(new Vec3(p.getX(), p.yo + 0.03, p.getZ()), now, 1.5));
            } else if (!wasOnGround && onGround) {
                CIRCLES.add(new Circle(p.position().add(0, 0.03, 0), now, 0.9));
            }
        }
        wasOnGround = onGround;

        if (Module.TRAIL.on() && p.position().distanceToSqr(p.xo, p.yo, p.zo) > 0.002) {
            TRAIL.add(new Point(p.position(), now));
        }

        if (Module.FIREFLIES.on()) {
            for (int i = 0; i < 3 && FIREFLIES.size() < 70; i++) {
                Vec3 at = p.position().add(rand(24), Math.random() * 5, rand(24));
                FIREFLIES.add(new Firefly(at, now, 4000 + (long) (Math.random() * 4000), Math.random() * 6.28));
            }
        }

        CIRCLES.removeIf(c -> now - c.born() > CIRCLE_MS);
        SPARKS.removeIf(s -> now - s.born() > s.life());
        BUBBLES.removeIf(b -> now - b.born() > BUBBLE_MS);
        TRAIL.removeIf(t -> now - t.born() > TRAIL_MS);
        FIREFLIES.removeIf(f -> now - f.born() > f.life());
    }

    /** Called every frame, so all motion is smooth regardless of the tick rate. */
    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || context.consumers() == null || context.matrixStack() == null) return;

        Camera camera = context.camera();
        Draw d = new Draw(context.consumers().getBuffer(RenderType.debugQuads()),
                context.matrixStack().last().pose(), camera.getPosition());
        Vector3f r = new Vector3f(1, 0, 0).rotate(camera.rotation());
        Vector3f u = new Vector3f(0, 1, 0).rotate(camera.rotation());
        Vec3 right = new Vec3(r.x(), r.y(), r.z()), up = new Vec3(u.x(), u.y(), u.z());
        float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
        long now = System.currentTimeMillis();

        if (Module.JUMP_CIRCLE.on() || Module.KILL_EFFECT.on()) {
            for (Circle c : CIRCLES) {
                float t = (now - c.born()) / (float) CIRCLE_MS;
                if (t < 0 || t > 1) continue;
                double radius = 0.15 + c.size() * (1 - Math.pow(1 - t, 3));
                float fade = 1 - t;
                d.ring(c.pos(), X, Z, radius * 0.55, radius, 0, 0.75f * fade);
                d.ring(c.pos(), X, Z, radius, radius + 0.04, fade, fade);
            }
        }

        if (Module.HIT_BUBBLES.on()) {
            for (Bubble b : BUBBLES) {
                float t = (now - b.born()) / (float) BUBBLE_MS;
                double radius = 0.15 + 0.7 * (1 - Math.pow(1 - t, 3));
                float fade = Math.max(0, 1 - t);
                d.ring(b.pos(), right, up, radius * 0.7, radius, 0, 0.8f * fade);
                d.ring(b.pos(), right, up, radius, radius + 0.025, fade, fade);
            }
        }

        for (Spark s : SPARKS) {
            float t = (now - s.born()) / (float) s.life();
            double seconds = (now - s.born()) / 1000.0;
            // Drag slows the spark down, gravity pulls it.
            Vec3 pos = s.pos().add(s.velocity().scale((1 - Math.exp(-3 * seconds)) / 3))
                    .add(0, -1.6 * seconds * seconds, 0);
            float fade = Math.max(0, 1 - t);
            d.glow(pos, right, up, 0.11 * fade + 0.02, Theme.color(s.color()), fade);
            d.glow(pos, right, up, 0.035, 0xFFFFFF, fade);
        }

        if (Module.TRAIL.on() && !TRAIL.isEmpty()) {
            List<Point> points = new ArrayList<>(TRAIL);
            points.add(new Point(p.getPosition(partial), now));
            for (int i = 1; i < points.size(); i++) {
                Point a = points.get(i - 1), b = points.get(i);
                if (a.pos().distanceToSqr(b.pos()) > 4) continue; // teleport
                float fa = Math.max(0, 1 - (now - a.born()) / (float) TRAIL_MS);
                float fb = Math.max(0, 1 - (now - b.born()) / (float) TRAIL_MS);
                int ca = Theme.color(i * 0.2f), cb = Theme.color((i + 1) * 0.2f);
                d.quad(a.pos().add(0, 0.1, 0), Theme.alpha(ca, 0.6f * fa),
                        b.pos().add(0, 0.1, 0), Theme.alpha(cb, 0.6f * fb),
                        b.pos().add(0, 0.9, 0), Theme.alpha(cb, 0),
                        a.pos().add(0, 0.9, 0), Theme.alpha(ca, 0));
            }
        }

        if (Module.CHINA_HAT.on() && !mc.options.getCameraType().isFirstPerson() && !p.isInvisible()) {
            Vec3 rim = p.getPosition(partial).add(0, p.getBbHeight() + 0.02, 0);
            Vec3 tip = rim.add(0, 0.3, 0);
            double radius = 0.58;
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
                Vec3 pa = rim.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
                Vec3 pb = rim.add(Math.cos(b) * radius, 0, Math.sin(b) * radius);
                d.quad(tip, Theme.alpha(Theme.color((float) a), 0.85f),
                        pa, Theme.alpha(Theme.color((float) a), 0.45f),
                        pb, Theme.alpha(Theme.color((float) b), 0.45f),
                        tip, Theme.alpha(Theme.color((float) b), 0.85f));
            }
            d.ring(rim, X, Z, radius, radius + 0.025, 1, 1);
        }

        if (Module.TARGET_RING.on() && target != null && target.isAlive() && !target.isInvisible()) {
            double wave = Math.sin(now / 350.0);
            double direction = Math.cos(now / 350.0);
            double height = target.getBbHeight();
            Vec3 center = target.getPosition(partial).add(0, height * (0.5 + 0.5 * wave), 0);
            double radius = target.getBbWidth() * 0.95;
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
                Vec3 pa = center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
                Vec3 pb = center.add(Math.cos(b) * radius, 0, Math.sin(b) * radius);
                Vec3 tail = Y.scale(-0.4 * direction);
                int ca = Theme.color((float) a), cb = Theme.color((float) b);
                d.quad(pa, Theme.alpha(ca, 0.8f), pb, Theme.alpha(cb, 0.8f),
                        pb.add(tail), Theme.alpha(cb, 0), pa.add(tail), Theme.alpha(ca, 0));
            }
            d.ring(center, X, Z, radius, radius + 0.03, 1, 1);
        }

        if (Module.FIREFLIES.on()) {
            for (Firefly f : FIREFLIES) {
                float t = (now - f.born()) / (float) f.life();
                float fade = (float) Math.max(0, Math.sin(Math.PI * Math.min(1, t)));
                double time = now / 1000.0 + f.phase();
                Vec3 pos = f.pos().add(Math.sin(time * 0.9) * 0.5, Math.sin(time * 1.4) * 0.3, Math.cos(time * 0.7) * 0.5);
                d.glow(pos, right, up, 0.12, Theme.color((float) f.phase()), 0.7f * fade);
                d.glow(pos, right, up, 0.025, 0xFFFFFF, fade);
            }
        }
    }

    private static double rand(double spread) {
        return (Math.random() - 0.5) * spread;
    }
}
