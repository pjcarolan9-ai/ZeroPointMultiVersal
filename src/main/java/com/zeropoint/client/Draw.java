package com.zeropoint.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Small coloured-quad helpers. Coordinates are world positions relative to the camera. */
final class Draw {
    static BufferBuilder buf;
    static Matrix4f mat;

    static void v(Vec3 p, int rgb, float a) {
        buf.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
           .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Math.max(0, Math.min(1, a)))
           .endVertex();
    }

    static void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ca, float aa, int cc, float ac) {
        v(a, ca, aa); v(b, ca, aa); v(c, cc, ac); v(d, cc, ac);
    }

    static Vec3 at(Vec3 c, Vec3 u, Vec3 w, double ang, double r) {
        return c.add(u.scale(Math.cos(ang) * r)).add(w.scale(Math.sin(ang) * r));
    }

    /** Flat ring in the plane (u, w), fading from inner to outer colour, with optional swirl streaks. */
    static void ring(Vec3 c, Vec3 u, Vec3 w, double r0, double r1, int c0, float a0, int c1, float a1,
                     double spin, double swirl) {
        int n = 120;
        for (int i = 0; i < n; i++) {
            double t = Math.PI * 2 * i / n, s = Math.PI * 2 * (i + 1) / n;
            float k = swirl == 0 ? 1 : (float) (0.65 + 0.35 * Math.sin(t * 7 - spin + swirl) * Math.sin(t * 3 - spin * 0.6));
            quad(at(c, u, w, t, r0), at(c, u, w, s, r0), at(c, u, w, s, r1), at(c, u, w, t, r1),
                 c0, a0 * k, c1, a1 * k);
        }
    }

    static void line(Vec3 a, Vec3 b, double width, int rgb, float alpha) {
        Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5)).normalize().scale(width);
        quad(a.add(side), a.subtract(side), b.subtract(side), b.add(side), rgb, alpha, rgb, alpha);
    }

    static void cube(Vec3 c, double s, double rot, int rgb, float a) {
        Vec3 x = new Vec3(Math.cos(rot) * s, Math.sin(rot) * s, 0), y = new Vec3(-Math.sin(rot) * s, Math.cos(rot) * s, 0);
        Vec3 z = new Vec3(0, 0, s);
        Vec3[][] faces = {{z, x, y}, {z.scale(-1), x, y}, {x, y, z}, {x.scale(-1), y, z}, {y, x, z}, {y.scale(-1), x, z}};
        float[] shade = {0.8f, 0.6f, 0.7f, 0.5f, 1f, 0.4f};
        for (int i = 0; i < 6; i++) {
            Vec3 o = c.add(faces[i][0]), u = faces[i][1], w = faces[i][2];
            int col = ((int) ((rgb >> 16 & 255) * shade[i]) << 16) | ((int) ((rgb >> 8 & 255) * shade[i]) << 8)
                    | (int) ((rgb & 255) * shade[i]);
            quad(o.add(u).add(w), o.subtract(u).add(w), o.subtract(u).subtract(w), o.add(u).subtract(w), col, a, col, a);
        }
    }

    static void sphere(Vec3 c, double r, int rgb, float a) {
        int n = 40, m = 24;
        for (int j = 0; j < m; j++) for (int i = 0; i < n; i++) {
            v(point(c, r, i, j, n, m), rgb, a); v(point(c, r, i + 1, j, n, m), rgb, a);
            v(point(c, r, i + 1, j + 1, n, m), rgb, a); v(point(c, r, i, j + 1, n, m), rgb, a);
        }
    }

    static Vec3 point(Vec3 c, double r, int i, int j, int n, int m) {
        double t = Math.PI * 2 * i / n, p = Math.PI * j / m - Math.PI / 2;
        return c.add(Math.cos(t) * Math.cos(p) * r, Math.sin(p) * r, Math.sin(t) * Math.cos(p) * r);
    }
}
