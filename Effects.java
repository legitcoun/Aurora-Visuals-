package dev.aurora.fx;

import dev.aurora.Module;
import dev.aurora.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** World effects built only from client-side particles, so the server never sees them. */
public final class Effects {
    private static final class Ring {
        final double x, y, z;
        int age;
        Ring(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    }

    private static final List<Ring> RINGS = new ArrayList<>();
    private static boolean wasOnGround = true;

    public static LivingEntity target;
    public static long lastHit;
    public static int combo;
    private static int lastHurtTime;

    public static void attack(Entity entity) {
        if (!(entity instanceof LivingEntity living)) return;
        if (living != target) combo = 0;
        target = living;
        combo++;
        lastHit = System.currentTimeMillis();

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !Module.HIT_PARTICLES.on()) return;
        double cy = living.getY() + living.getBbHeight() * 0.6;
        for (int i = 0; i < 14; i++) {
            mc.level.addParticle(dust(i * 0.4f, 1.1f),
                    living.getX() + rand(0.5), cy + rand(0.5), living.getZ() + rand(0.5), 0, 0, 0);
        }
        for (int i = 0; i < 6; i++) {
            mc.level.addParticle(ParticleTypes.ENCHANTED_HIT,
                    living.getX(), cy, living.getZ(), rand(1.0), rand(1.0), rand(1.0));
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            target = null;
            combo = 0;
            RINGS.clear();
            return;
        }
        if (mc.isPaused()) return;

        // Combo resets when we take damage or stop hitting.
        if (p.hurtTime > lastHurtTime) combo = 0;
        lastHurtTime = p.hurtTime;
        long since = System.currentTimeMillis() - lastHit;
        if (since > 3000) combo = 0;

        if (target != null && target.isDeadOrDying() && since < 2000) {
            if (Module.KILL_EFFECT.on()) killBurst(mc, target);
            target = null;
        } else if (target != null && (since > 5000 || target.isRemoved())) {
            target = null;
        }

        boolean onGround = p.onGround();
        if (Module.JUMP_CIRCLE.on() && wasOnGround && !onGround && p.getDeltaMovement().y > 0) {
            RINGS.add(new Ring(p.getX(), p.yo + 0.05, p.getZ()));
        }
        wasOnGround = onGround;

        RINGS.removeIf(r -> ++r.age > 8);
        for (Ring r : RINGS) {
            double radius = 0.3 + r.age * 0.18;
            for (int i = 0; i < 32; i++) {
                double a = Math.PI * 2 * i / 32;
                mc.level.addParticle(dust(i * 0.2f, 0.6f),
                        r.x + Math.cos(a) * radius, r.y, r.z + Math.sin(a) * radius, 0, 0, 0);
            }
        }

        boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.003;
        if (Module.TRAIL.on() && moving) {
            mc.level.addParticle(dust(0, 0.9f), p.getX() + rand(0.2), p.getY() + 0.15, p.getZ() + rand(0.2), 0, 0, 0);
        }

        // Only in third person, otherwise it would cover the view.
        if (Module.CHINA_HAT.on() && !mc.options.getCameraType().isFirstPerson() && !p.isInvisible()) {
            double top = p.getY() + p.getBbHeight() + 0.28;
            for (int layer = 0; layer < 4; layer++) {
                double radius = 0.12 + layer * 0.14;
                int points = 8 + layer * 8;
                for (int i = 0; i < points; i++) {
                    double a = Math.PI * 2 * i / points;
                    mc.level.addParticle(dust(i * 0.25f, 0.35f),
                            p.getX() + Math.cos(a) * radius, top - layer * 0.08, p.getZ() + Math.sin(a) * radius, 0, 0, 0);
                }
            }
        }
    }

    private static void killBurst(Minecraft mc, LivingEntity e) {
        for (int i = 0; i < 60; i++) {
            double a = i * 0.45, h = i / 60.0 * 2.4;
            mc.level.addParticle(dust(i * 0.15f, 1.4f),
                    e.getX() + Math.cos(a) * 0.7, e.getY() + h, e.getZ() + Math.sin(a) * 0.7, 0, 0, 0);
            if (i % 4 == 0) {
                mc.level.addParticle(ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(),
                        rand(0.3), rand(0.3), rand(0.3));
            }
        }
    }

    private static DustParticleOptions dust(float offset, float size) {
        return new DustParticleOptions(Theme.color(offset) & 0xFFFFFF, size);
    }

    private static double rand(double spread) {
        return (Math.random() - 0.5) * spread;
    }
}
