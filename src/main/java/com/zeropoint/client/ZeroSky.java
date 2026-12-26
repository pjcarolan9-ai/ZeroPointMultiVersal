package com.zeropoint.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Sky of the Zero Point Universe: deep nebula, a ringed violet sun and a small cold moon. */
final class ZeroSky extends DimensionSpecialEffects {
    ZeroSky() { super(Float.NaN, false, SkyType.NONE, false, false); }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) { return colour; }

    @Override
    public boolean isFoggyAt(int x, int z) { return false; }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, PoseStack pose, Camera camera,
                             Matrix4f projection, boolean foggy, Runnable setupFog) {
        float time = level.getGameTime() % 72000 + partial;
        Draw.mat = pose.last().pose();
        Draw.buf = Tesselator.getInstance().getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        Sprites.skybox(1, 0x90C8FF);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        body(new Vec3(0.3, 0.55, -1), 9, time, 0xD080FF, true);
        body(new Vec3(-1, 0.3, 0.4), 4, -time, 0x70F0E0, false);
        Sprites.quad(Sprites.SIGIL, new Vec3(0, 34, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 30, time * 0.0012,
                0x9060FF, 0.28f);
        aurora(time);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        return true;
    }

    private static void aurora(float time) {
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        Draw.buf.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        int[] colours = {0x30F0C0, 0x8060FF, 0xFF60D0};
        for (int band = 0; band < 3; band++) {
            for (int i = 0; i < 90; i++) {
                Vec3 a = ribbon(band, i, time), b = ribbon(band, i + 1, time);
                float fa = (float) (0.16 + 0.12 * Math.sin(i * 0.5 + time * 0.02 + band)),
                      fb = (float) (0.16 + 0.12 * Math.sin((i + 1) * 0.5 + time * 0.02 + band));
                Draw.v(a, colours[band], fa); Draw.v(b, colours[band], fb);
                Draw.v(b.add(0, 7, 0), colours[band], 0); Draw.v(a.add(0, 7, 0), colours[band], 0);
            }
        }
        for (int i = 0; i < 4; i++) {                                  // shooting stars
            float life = (time + i * 71) % (150 + i * 37);
            if (life > 22) continue;
            double q = i * 1.9 + Math.floor((time + i * 71) / (150 + i * 37)) * 2.3;
            Vec3 start = new Vec3(Math.cos(q) * 26, 22 + i * 2, Math.sin(q) * 26);
            Vec3 way = new Vec3(-Math.sin(q), -0.45, Math.cos(q));
            Vec3 head = start.add(way.scale(life * 0.9));
            Draw.line(head.subtract(way.scale(5)), head, 0.09, 0xFFFFFF, 1 - life / 22);
        }
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(Draw.buf.end());
    }

    private static Vec3 ribbon(int band, int i, float time) {
        double q = i * Math.PI * 2 / 90;
        double height = 8 + band * 5 + Math.sin(q * 3 + time * 0.008 + band * 2) * 4 + Math.sin(q * 7 - time * 0.013) * 1.5;
        double radius = 30 - band * 2 + Math.sin(q * 5 + time * 0.006) * 2;
        return new Vec3(Math.cos(q) * radius, height, Math.sin(q) * radius);
    }

    private static void body(Vec3 direction, double size, float time, int colour, boolean ringed) {
        Vec3 d = direction.normalize(), u = d.cross(new Vec3(0, 1, 0)).normalize(), w = u.cross(d), p = d.scale(36);
        Sprites.quad(Sprites.GLOW, p, u, w, size * 1.8, 0, colour, 0.6f);
        Sprites.quad(Sprites.LENS, p, u, w, size, time * 0.004, 0xFFFFFF, 0.9f);
        if (!ringed) return;
        Sprites.quad(Sprites.RUNES, p, u, w, size * 1.6, time * 0.001, colour, 0.5f);
        Sprites.quad(Sprites.DISC, p, u, w.scale(0.25).add(d.scale(0.97)).normalize(), size * 1.9, time * 0.003, colour, 0.8f);
    }
}
