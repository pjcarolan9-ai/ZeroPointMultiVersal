package com.zeropoint.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.zeropoint.Universe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Random;

/** Living magic in the Zero Point Universe: wandering wisps, and beacons and circles over the landmarks. */
@Mod.EventBusSubscriber(modid = "zeropoint", value = Dist.CLIENT)
public class Realm {
    private static final Vec3[] LANDMARKS = {new Vec3(0.5, 101, 0.5), new Vec3(230.5, 101, 40.5), new Vec3(-189.5, 109, 160.5)};
    private static final int[] COLOURS = {0xC080FF, 0xFFD070, 0x60F0E0};

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level == null
                || mc.level.dimension() != Universe.KEY) return;
        Vec3 cam = e.getCamera().getPosition();
        float time = mc.level.getGameTime() % 72000 + e.getPartialTick();
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        Draw.mat = pose.last().pose();
        Draw.buf = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        wisps(cam, time);
        for (int i = 0; i < 3; i++) beacon(LANDMARKS[i], COLOURS[i], cam, time);
        Vec3 x = new Vec3(1, 0, 0), z = new Vec3(0, 0, 1);
        Sprites.quad(Sprites.SIGIL, LANDMARKS[0].add(0, 0.08, 0).subtract(cam), x, z, 20, time * 0.004, 0xB070FF, 0.7f);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    /** One small spirit per cell of space; each stays in its own part of the world. */
    private static void wisps(Vec3 cam, float time) {
        int cell = 14;
        int cx = (int) Math.floor(cam.x / cell), cy = (int) Math.floor(cam.y / cell), cz = (int) Math.floor(cam.z / cell);
        for (int a = -2; a <= 2; a++) for (int b = -1; b <= 1; b++) for (int c = -2; c <= 2; c++) {
            Random r = new Random((cx + a) * 73856093L ^ (cy + b) * 19349663L ^ (cz + c) * 83492791L);
            if (r.nextFloat() > 0.6f) continue;
            double phase = r.nextDouble() * 6.28;
            Vec3 p = new Vec3((cx + a + r.nextDouble()) * cell + Math.sin(time * 0.02 + phase) * 2.5,
                    (cy + b + r.nextDouble()) * cell + Math.sin(time * 0.035 + phase) * 1.2,
                    (cz + c + r.nextDouble()) * cell + Math.cos(time * 0.017 + phase) * 2.5).subtract(cam);
            double distance = p.length();
            if (distance < 2) continue;
            Vec3 view = p.normalize(), right = view.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(view);
            float glow = (float) (0.55 + 0.35 * Math.sin(time * 0.09 + phase)) * (float) Math.max(0, 1 - distance / 36);
            int colour = COLOURS[r.nextInt(3)];
            Sprites.quad(Sprites.GLOW, p, right, up, 0.55, 0, colour, glow);
            Sprites.quad(Sprites.GLOW, p, right, up, 0.12, 0, 0xFFFFFF, Math.min(1, glow * 2));
        }
    }

    /** A pillar of light and a turning rune circle, pulled closer when far away so it is always on the horizon. */
    private static void beacon(Vec3 at, int colour, Vec3 cam, float time) {
        Vec3 rel = at.subtract(cam);
        double flat = Math.hypot(rel.x, rel.z), scale = flat > 130 ? 130 / flat : 1;
        Vec3 base = rel.add(0, 62, 0).scale(scale), top = rel.add(0, 170, 0).scale(scale);
        Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Draw.line(base, top, 3 * scale, colour, 0.22f);
        Draw.line(base, top, 0.6 * scale, 0xFFFFFF, 0.6f);
        BufferUploader.drawWithShader(Draw.buf.end());
        Vec3 x = new Vec3(1, 0, 0), z = new Vec3(0, 0, 1);
        Sprites.quad(Sprites.RUNES, base, x, z, 26 * scale, time * 0.005, colour, 0.8f);
        Sprites.quad(Sprites.RUNES, base.add(0, 9 * scale, 0), x, z, 15 * scale, -time * 0.009, colour, 0.6f);
        Sprites.quad(Sprites.GLOW, base, x, z, 30 * scale, 0, colour, 0.35f);
    }
}
