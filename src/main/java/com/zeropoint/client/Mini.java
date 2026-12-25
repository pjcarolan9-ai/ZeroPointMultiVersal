package com.zeropoint.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/** The small black holes thrown by the Zero Point Scepter. */
@Mod.EventBusSubscriber(modid = "zeropoint", value = Dist.CLIENT)
public class Mini {
    private static final int LIFE = 60;
    private static final List<Hole> holes = new ArrayList<>();

    private static final class Hole {
        final Vec3 at;
        int age;
        Hole(Vec3 at) { this.at = at; }
    }

    public static void add(Vec3 at) { holes.add(new Hole(at)); }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused()) return;
        if (mc.level == null) { holes.clear(); return; }
        holes.removeIf(h -> ++h.age >= LIFE);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (holes.isEmpty() || e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        Draw.mat = pose.last().pose();
        Draw.buf = Tesselator.getInstance().getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        for (Hole h : holes) {
            float t = h.age + e.getPartialTick();
            float open = Math.min(1, t / 10), close = Math.max(0, Math.min(1, (LIFE - t) / 8));
            double r = 0.75 * open * close;
            Vec3 c = h.at.subtract(e.getCamera().getPosition());
            if (r > 0.02) {
                RenderSystem.depthMask(true);
                RenderSystem.defaultBlendFunc();
                Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                Draw.sphere(c, r, 0x000000, 1);
                BufferUploader.drawWithShader(Draw.buf.end());
            }
            RenderSystem.depthMask(false);
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            Sprites.hole(t, c, r, open * close, 1);
            float burst = Math.max(0, (t - (LIFE - 10)) / 10);
            if (burst > 0) {
                Vec3 view = c.normalize(), right = view.cross(new Vec3(0, 1, 0)).normalize();
                Sprites.quad(Sprites.GLOW, c, right, right.cross(view), 1 + 6 * burst, 0, 0xE0A0FF, 1 - burst);
            }
        }
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }
}
