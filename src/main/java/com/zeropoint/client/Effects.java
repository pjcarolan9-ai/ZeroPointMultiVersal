package com.zeropoint.client;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import java.util.Random;

/** Additive light layers for the End Rewriting. */
final class Effects {
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);

    /** Soft round glow, a cheap stand-in for bloom. */
    static void glow(Vec3 c, Vec3 u, Vec3 w, double r, int rgb, float a) {
        Draw.ring(c, u, w, 0, r, rgb, a, rgb, 0, 0, 0);
    }

    /** Halo, spinning filaments and rune circles around the hole. */
    static void corona(float t, Vec3 c, double r, float runes) {
        Vec3 view = c.normalize(), right = view.cross(Y).normalize(), up = right.cross(view);
        Draw.ring(c, right, up, r * 1.0, r * 1.6, 0xFFE0A0, 0.8f, 0xFF7020, 0, 0, 0);
        Draw.ring(c, right, up, r * 1.2, r * 4.6, 0xC040FF, 0.3f, 0x5000C0, 0, 0, 0);
        Random rand = new Random(3);
        for (int i = 0; i < 90; i++) {
            double start = rand.nextDouble() * 6.283 + t * (0.05 + rand.nextDouble() * 0.12);
            double rad = r * (1.08 + rand.nextDouble() * 1.1), len = 0.4 + rand.nextDouble() * 1.4;
            int col = rad < r * 1.4 ? 0xFFF0C0 : rad < r * 1.8 ? 0xFFA030 : 0xE040C0;
            Vec3 prev = Draw.at(c, right, up, start, rad);
            for (int s = 1; s <= 10; s++) {
                Vec3 next = Draw.at(c, right, up, start + len * s / 10, rad - r * 0.025 * s);
                Draw.line(prev, next, r * 0.018, col, s / 10f);
                prev = next;
            }
        }
        if (runes <= 0) return;
        runeBand(c, right, up, r * 2.0, r * 2.5, t * 0.012, 26, 0xFFB840, runes);
        runeBand(c, right, up, r * 2.85, r * 3.4, -t * 0.008, 34, 0xA840FF, runes);
        // two tilted orbit hoops and the vertical lance of light
        for (int i = 0; i < 2; i++) {
            double tilt = t * 0.01 + i * 1.6;
            Vec3 u = right.scale(0.25), w = up.scale(Math.cos(tilt * 0.3)).add(view.scale(Math.sin(tilt * 0.3)));
            Draw.ring(c, u, w, r * 3.7, r * 3.78, 0xC060FF, runes, 0xC060FF, runes, 0, 0);
        }
        Draw.line(c.add(up.scale(r * 7)), c.subtract(up.scale(r * 7)), r * 0.06, 0xFFC060, 0.7f * runes);
    }

    private static void runeBand(Vec3 c, Vec3 u, Vec3 w, double r0, double r1, double spin, int glyphs, int rgb, float a) {
        Draw.ring(c, u, w, r0, r1, rgb, 0.12f * a, rgb, 0.12f * a, 0, 0);
        for (double edge : new double[]{r0, r1})
            Draw.ring(c, u, w, edge, edge + (r1 - r0) * 0.07, rgb, a, rgb, a, 0, 0);
        Random rand = new Random(glyphs);
        double slot = Math.PI * 2 / glyphs, cell = (r1 - r0) * 0.22;
        for (int i = 0; i < glyphs; i++)
            for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) {
                if (rand.nextBoolean()) continue;
                double a0 = spin + slot * (i + 0.2 + x * 0.2), a1 = a0 + slot * 0.18;
                double q0 = r0 + cell * (0.7 + y), q1 = q0 + cell * 0.9;
                Draw.quad(Draw.at(c, u, w, a0, q0), Draw.at(c, u, w, a1, q0), Draw.at(c, u, w, a1, q1),
                          Draw.at(c, u, w, a0, q1), rgb, a, rgb, a);
            }
    }

    /** Wavy bands of light across the whole sky. */
    static void streaks(float t, float mood, double radius) {
        if (mood <= 0) return;
        Random rand = new Random(21);
        for (int i = 0; i < 26; i++) {
            double lat = -0.05 + rand.nextDouble() * 1.0, lon = rand.nextDouble() * 6.283, len = 0.5 + rand.nextDouble();
            Vec3 prev = null;
            for (int s = 0; s <= 24; s++) {
                double a = lon + len * s / 24 + t * 0.003;
                double b = lat + Math.sin(s * 0.45 + i + t * 0.04) * 0.04;
                Vec3 p = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b)).scale(radius);
                if (prev != null) {
                    float fade = mood * (float) Math.sin(Math.PI * s / 24);
                    Draw.line(prev, p, radius * 0.012, 0x9020FF, 0.25f * fade);
                    Draw.line(prev, p, radius * 0.0025, 0xE060FF, 0.8f * fade);
                }
                prev = p;
            }
        }
    }

    /** Embers spiralling into the hole, drawn as short trails. */
    static void sparks(float t, Vec3 c, float a) {
        if (a <= 0) return;
        Random rand = new Random(99);
        for (int i = 0; i < 500; i++) {
            double ang = rand.nextDouble() * 6.283, height = rand.nextDouble() * 34 - 18;
            double dist = 10 + rand.nextDouble() * 42, speed = 0.004 + rand.nextDouble() * 0.008;
            double k = (rand.nextDouble() + t * speed) % 1;
            int col = i % 3 == 0 ? 0xFFA030 : i % 3 == 1 ? 0xD050FF : 0x60C0FF;
            Draw.line(spiral(c, ang, height, dist, k), spiral(c, ang, height, dist, Math.min(1, k + 0.035)),
                    0.08, col, a * (float) Math.min(1, k * 3));
        }
    }

    private static Vec3 spiral(Vec3 c, double ang, double height, double dist, double k) {
        double keep = 1 - k * k, a = ang + k * 3.5;
        return c.add(Math.cos(a) * dist * keep, height * keep, Math.sin(a) * dist * keep);
    }

    /** Star-shaped lens flare where the scepter head sits in first person. */
    static void flare(float t, Camera camera, float a) {
        if (a <= 0 || camera.isDetached()) return;
        Vec3 f = new Vec3(camera.getLookVector()), u = new Vec3(camera.getUpVector()),
             r = new Vec3(camera.getLeftVector()).scale(-1);
        Vec3 p = f.add(r.scale(0.42)).add(u.scale(0.02));
        double size = 0.14 + 0.02 * Math.sin(t * 0.6);
        glow(p, r, u, size * 0.7, 0xFF80FF, 0.8f * a);
        glow(p, r, u, size * 0.22, 0xFFFFFF, a);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + t * 0.01, len = size * (i % 2 == 0 ? 1.5 : 0.8);
            Vec3 tip = Draw.at(p, r, u, ang, len);
            Draw.quad(Draw.at(p, r, u, ang + 1.57, size * 0.05), Draw.at(p, r, u, ang - 1.57, size * 0.05),
                      tip, tip, 0xFFD0FF, 0.9f * a, 0xC040FF, 0);
        }
    }

    /** Sunburst along the ground at the moment of rewriting. */
    static void climax(float t, Vec3 floor, float a) {
        if (a <= 0) return;
        Vec3 g = floor.add(0, 1.5, 0);
        double grow = Math.min(1, (t - 440) / 60.0);
        glow(g, X, Z, 30 + 90 * grow, 0xFFE070, a);
        glow(g, X, Z, 15 + 40 * grow, 0xFFFFFF, a);
        for (int i = 0; i < 36; i++) {
            double ang = i * 0.1745 + t * 0.004;
            Vec3 tip = Draw.at(g, X, Z, ang, 110 * grow).add(0, 12 + (i * 7) % 40, 0);
            Draw.quad(Draw.at(g, X, Z, ang - 0.06, 4), Draw.at(g, X, Z, ang + 0.06, 4), tip, tip,
                    0xFFF0B0, a, i % 2 == 0 ? 0xFF8020 : 0xFF30C0, 0);
        }
        Draw.ring(g, X, Z, 100 * grow, 100 * grow + 9, 0xFFFFFF, a, 0xFF40A0, 0, 0, 0);
    }
}
