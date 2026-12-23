package dev.aurora.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aurora.Theme;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Small helper for coloured world-space quads, relative to the camera. */
record Draw(VertexConsumer buffer, Matrix4f matrix, Vec3 camera) {
    void vertex(Vec3 p, int color) {
        buffer.addVertex(matrix, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z))
                .setColor(color);
    }

    void quad(Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
        vertex(a, ca);
        vertex(b, cb);
        vertex(c, cc);
        vertex(d, cd);
    }

    /** Gradient ring in the plane spanned by the unit vectors u and v. */
    void ring(Vec3 center, Vec3 u, Vec3 v, double inner, double outer, float innerAlpha, float outerAlpha) {
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2 * i / segments, b = Math.PI * 2 * (i + 1) / segments;
            Vec3 da = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            Vec3 db = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            int ca = Theme.color((float) a), cb = Theme.color((float) b);
            quad(center.add(da.scale(inner)), Theme.alpha(ca, innerAlpha),
                    center.add(da.scale(outer)), Theme.alpha(ca, outerAlpha),
                    center.add(db.scale(outer)), Theme.alpha(cb, outerAlpha),
                    center.add(db.scale(inner)), Theme.alpha(cb, innerAlpha));
        }
    }

    /** Soft glowing dot that faces the camera. */
    void glow(Vec3 center, Vec3 right, Vec3 up, double radius, int color, float alpha) {
        int core = Theme.alpha(color, alpha), edge = Theme.alpha(color, 0);
        int segments = 8;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2 * i / segments, b = Math.PI * 2 * (i + 1) / segments;
            Vec3 pa = center.add(right.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
            Vec3 pb = center.add(right.scale(Math.cos(b) * radius)).add(up.scale(Math.sin(b) * radius));
            quad(center, core, pa, edge, pb, edge, center, core);
        }
    }
}
