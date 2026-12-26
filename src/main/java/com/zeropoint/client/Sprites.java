package com.zeropoint.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** High-resolution textured layers. Each call draws its own batch, so call these outside Draw batches. */
final class Sprites {
    static final ResourceLocation DISC = fx("disc"), LENS = fx("lens"), GLOW = fx("glow"),
            RUNES = fx("runes"), SIGIL = fx("sigil");
    private static final ResourceLocation[] SKY = {fx("sky_north"), fx("sky_east"), fx("sky_south"),
            fx("sky_west"), fx("sky_up"), fx("sky_down")};

    private static ResourceLocation fx(String n) { return new ResourceLocation("zeropoint", "textures/fx/" + n + ".png"); }

    private static void start(ResourceLocation tex) {
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, tex);
        Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
    }

    private static void finish() {
        BufferUploader.drawWithShader(Draw.buf.end());
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    private static void vertex(Vec3 p, int rgb, float a, float u, float v) {
        Draw.buf.vertex(Draw.mat, (float) p.x, (float) p.y, (float) p.z)
                .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Math.max(0, Math.min(1, a)))
                .uv(u, v).endVertex();
    }

    /** A spinning square of the given half-size in the plane (u, w). */
    static void quad(ResourceLocation tex, Vec3 c, Vec3 u, Vec3 w, double half, double spin, int rgb, float a) {
        if (a <= 0.004f || half <= 0.01) return;
        Vec3 x = u.scale(Math.cos(spin)).add(w.scale(Math.sin(spin))).scale(half);
        Vec3 y = w.scale(Math.cos(spin)).subtract(u.scale(Math.sin(spin))).scale(half);
        start(tex);
        vertex(c.subtract(x).add(y), rgb, a, 0, 0);
        vertex(c.add(x).add(y), rgb, a, 1, 0);
        vertex(c.add(x).subtract(y), rgb, a, 1, 1);
        vertex(c.subtract(x).subtract(y), rgb, a, 0, 1);
        finish();
    }

    /** Six seamless nebula faces around the camera, drawn in place of the sky. */
    static void skybox(float a) { skybox(a, 0xFFFFFF); }

    static void skybox(float a, int tint) {
        if (a <= 0.004f) return;
        for (int face = 0; face < 6; face++) {
            start(SKY[face]);
            vertex(side(face, -1, -1), tint, a, 0, 0);
            vertex(side(face, -1, 1), tint, a, 0, 1);
            vertex(side(face, 1, 1), tint, a, 1, 1);
            vertex(side(face, 1, -1), tint, a, 1, 0);
            finish();
        }
    }

    private static Vec3 side(int face, double u, double v) {
        Vec3 d = switch (face) {
            case 0 -> new Vec3(u, -v, -1);
            case 1 -> new Vec3(1, -v, u);
            case 2 -> new Vec3(-u, -v, 1);
            case 3 -> new Vec3(-1, -v, -u);
            case 4 -> new Vec3(u, 1, -v);
            default -> new Vec3(u, -1, v);
        };
        return d.scale(40);
    }

    /** Glow, rune circles, lensed halo and swirling disc for a hole with the given radius. */
    static void hole(float t, Vec3 c, double r, float runes, float alpha) {
        Vec3 view = c.normalize(), right = view.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(view);
        quad(GLOW, c, right, up, r * 6, 0, 0x8020E0, 0.55f * alpha);
        quad(RUNES, c, right, up, r * 3.6, -t * 0.006, 0xA848FF, 0.9f * runes * alpha);
        quad(RUNES, c, right, up, r * 2.45, t * 0.011, 0xFFB838, 0.85f * runes * alpha);
        quad(LENS, c, right, up, r * 3.0, t * 0.02, 0xFFFFFF, alpha);
        quad(LENS, c, right, up, r * 3.1, -t * 0.033, 0xFFFFFF, 0.5f * alpha);
        Vec3 flat = view.scale(0.96).add(up.scale(0.28)).normalize();
        quad(DISC, c, right, flat, r * 4.0, -t * 0.07, 0xFFFFFF, alpha);
        quad(DISC, c, right, flat, r * 4.5, -t * 0.043, 0xFFD0FF, 0.6f * alpha);
    }
}
