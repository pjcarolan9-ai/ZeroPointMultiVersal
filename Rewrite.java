package com.zeropoint.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** The End Rewriting event. Purely visual: the real world is never damaged. 30 seconds. */
@Mod.EventBusSubscriber(modid = "zeropoint", value = Dist.CLIENT)
public class Rewrite {
    private static final int LENGTH = 600;
    private static int age = -1;
    private static Vec3 hole;
    private static ClientLevel world;
    private static CloudStatus clouds;
    private static final List<Debris> debris = new ArrayList<>();

    private record Debris(Vec3 from, List<BlockFaces.Face> faces, double size, double delay, double phase) {}

    public static void start(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        world = mc.level;
        hole = at;
        if (age < 0) clouds = Minecraft.getInstance().options.cloudStatus().get();
        Minecraft.getInstance().options.cloudStatus().set(CloudStatus.OFF);
        age = 0;
        debris.clear();
        Curl.scan(world, at);
        Random r = new Random();
        for (int i = 0; i < 700; i++) {
            double ang = r.nextDouble() * Math.PI * 2, d = 5 + r.nextDouble() * 48;
            int x = (int) Math.floor(at.x + Math.cos(ang) * d), z = (int) Math.floor(at.z + Math.sin(ang) * d);
            BlockPos p = new BlockPos(x, world.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            BlockState s = world.getBlockState(p);
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            List<BlockFaces.Face> faces = new ArrayList<>();
            BlockFaces.add(faces, world, s, p, -0.5f, -0.5f, -0.5f, false);
            if (faces.isEmpty()) continue;
            debris.add(new Debris(Vec3.atCenterOf(p), faces, 0.25 + r.nextDouble() * 0.6, r.nextDouble(), r.nextDouble() * 6.28));
        }
    }

    private static void sound(SoundEvent s, float volume, float pitch) {
        var p = Minecraft.getInstance().player;
        if (p != null) world.playLocalSound(p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, volume, pitch, false);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || age < 0 || mc.isPaused()) return;
        if (mc.level != world) { finish(); return; }
        if (age == 1) sound(SoundEvents.BEACON_ACTIVATE, 1f, 0.5f);
        if (age == 60) sound(SoundEvents.WARDEN_SONIC_CHARGE, 1f, 0.5f);
        if (age == 120) sound(SoundEvents.END_PORTAL_SPAWN, 0.8f, 0.6f);
        if (age > 160 && age < 460 && age % 12 == 0) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.5f);
        if (age == 470) sound(SoundEvents.GENERIC_EXPLODE, 1f, 0.5f);
        if (++age >= LENGTH) finish();
    }

    private static void finish() {
        age = -1;
        Minecraft.getInstance().options.cloudStatus().set(clouds);
    }

    /** Replaces the sky: drawn straight after the vanilla sky, so all terrain stays in front. */
    @SubscribeEvent
    public static void sky(RenderLevelStageEvent e) {
        if (age < 0 || e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        PoseStack pose = e.getPoseStack();
        Draw.mat = pose.last().pose();
        Draw.buf = Tesselator.getInstance().getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        Sprites.skybox(mood(age + e.getPartialTick()));
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static float ramp(float t, float a, float b) {
        float x = Math.max(0, Math.min(1, (t - a) / (b - a)));
        return x * x * (3 - 2 * x);
    }

    /** 0..1 strength of the altered sky, fading out after the burst. */
    private static float mood(float t) { return ramp(t, 20, 120) * (1 - ramp(t, 540, 600)); }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (age < 0 || e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        float t = age + e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        Vec3 c = hole.subtract(cam);
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        Draw.mat = pose.last().pose();
        Draw.buf = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();

        // solid debris and curled land
        RenderSystem.depthMask(false);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        debris(t, cam, c);
        float curl = 2.0f * ramp(t, 100, 330) * (1 - ramp(t, 470, 560));
        Vec3 floor = new Vec3(hole.x, world.getHeight(Heightmap.Types.MOTION_BLOCKING,
                (int) Math.floor(hole.x), (int) Math.floor(hole.z)), hole.z).subtract(cam);
        Curl.land(floor, curl);
        Curl.water(floor, curl);

        float grow = ramp(t, 120, 300) * (1 + 0.6f * ramp(t, 300, 450)) * (1 - ramp(t, 450, 475));
        double r = 6.5 * grow;
        if (r > 0.05) {
            begin(); Draw.sphere(c, r, 0x000000, 1); end();
        }

        // additive light
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        begin();
        stars(t);
        if (r > 0.05) streams(t, c, r);
        burst(t, c);
        Curl.veins(floor, curl, t);
        end();
        groundCircle(t, cam);
        if (r > 0.05) Sprites.hole(t, c, r, ramp(t, 200, 270), 1);
        begin();
        Effects.streaks(t, mood(t), skyRadius() * 0.9);
        if (r > 0.05) Effects.corona(t, c, r, ramp(t, 200, 270));
        Effects.sparks(t, c, ramp(t, 100, 200) * (1 - ramp(t, 470, 520)));
        Effects.flare(t, e.getCamera(), ramp(t, 10, 50) * (1 - ramp(t, 460, 500)));
        Effects.climax(t, floor, ramp(t, 440, 470) * (1 - ramp(t, 500, 580)));
        end();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void begin() { Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); }
    private static void end() { BufferUploader.drawWithShader(Draw.buf.end()); }

    private static double skyRadius() { return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 1.6; }

    private static void stars(float t) {
        float m = mood(t);
        double r = skyRadius() * 0.98;
        Random rand = new Random(7);
        for (int i = 0; i < 500; i++) {
            Vec3 d = new Vec3(rand.nextGaussian(), rand.nextGaussian(), rand.nextGaussian()).normalize();
            Vec3 u = d.cross(new Vec3(0.3, 1, 0.2)).normalize(), w = d.cross(u);
            double s = r * (0.001 + rand.nextDouble() * 0.0025) * (0.6 + 0.4 * Math.sin(t * 0.2 + i));
            Vec3 p = d.scale(r);
            Draw.quad(p.add(u.scale(s)), p.add(w.scale(s)), p.subtract(u.scale(s)), p.subtract(w.scale(s)),
                    0xFFFFFF, m, 0xC9B0FF, m);
        }
    }

    private static void debris(float t, Vec3 cam, Vec3 c) {
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (Debris d : debris) {
            float k = ramp(t, 140 + (float) d.delay * 180, 300 + (float) d.delay * 165);
            if (k <= 0 || k >= 1) continue;
            Vec3 off = d.from.subtract(hole);
            double turn = k * k * 7, keep = 1 - k * k;
            Vec3 p = new Vec3(off.x * Math.cos(turn) - off.z * Math.sin(turn), off.y,
                              off.x * Math.sin(turn) + off.z * Math.cos(turn)).scale(keep);
            p = p.add(0, Math.sin(k * Math.PI) * 10, 0);
            double scale = d.size * 2 * (1 - 0.6 * k), turnZ = d.phase + k * 9, turnX = d.phase * 0.7 + k * 5;
            for (BlockFaces.Face f : d.faces)
                for (int v = 0; v < 4; v++) {
                    Vec3 corner = new Vec3(f.xyz()[v * 3], f.xyz()[v * 3 + 1], f.xyz()[v * 3 + 2])
                            .xRot((float) turnX).zRot((float) turnZ).scale(scale);
                    BlockFaces.vertex(c.add(p).add(corner), f.rgb(), 1, f.uv()[v * 2], f.uv()[v * 2 + 1]);
                }
        }
        BufferUploader.drawWithShader(Draw.buf.end());
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    private static void streams(float t, Vec3 c, double r) {
        Vec3 view = c.normalize(), right = view.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(view);
        Vec3 w = view.scale(0.96).add(up.scale(0.28)).normalize();
        for (int s = 0; s < 14; s++) {
            Vec3 prev = null;
            for (int i = 0; i <= 30; i++) {
                double k = i / 30.0, ang = s * 0.449 + k * 4 + t * 0.12;
                Vec3 p = Draw.at(c, right, w, ang, r * (8 - 6.8 * k)).add(up.scale(Math.sin(s * 2.1) * r * 2 * (1 - k)));
                float pulse = (float) (0.3 + 0.7 * Math.pow(Math.max(0, Math.sin(k * 9 - t * 0.35 + s)), 3));
                if (prev != null) Draw.line(prev, p, r * 0.03, s % 2 == 0 ? 0xC040FF : 0xFFB060, (float) k * pulse);
                prev = p;
            }
        }
    }

    private static void groundCircle(float t, Vec3 cam) {
        float a = ramp(t, 30, 90) * (1 - ramp(t, 440, 480));
        if (a <= 0) return;
        int ground = world.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(hole.x), (int) Math.floor(hole.z));
        Vec3 g = new Vec3(hole.x, ground + 0.3, hole.z).subtract(cam);
        Sprites.quad(Sprites.SIGIL, g, new Vec3(1, 0, 0), new Vec3(0, 0, 1), 26 * ramp(t, 30, 140), t * 0.01, 0xD060FF, a);
    }

    /** Opening beam, then the final shockwave and blue-edged rift sphere. */
    private static void burst(float t, Vec3 c) {
        var p = Minecraft.getInstance().player;
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (p != null && p.getMainHandItem().is(com.zeropoint.ZeroPoint.ULTIMATE.get()) && t > 30 && t < 150) {
            float a = ramp(t, 30, 50) * (1 - ramp(t, 120, 150));
            Vec3 hand = p.position().add(0, 2.4, 0).subtract(cam.getPosition());
            Draw.line(hand, c, 0.5, 0xA030FF, 0.5f * a);
            Draw.line(hand, c, 0.12, 0xFFFFFF, a);
        }
        float k = ramp(t, 465, 540);
        if (k > 0 && k < 1) {
            Draw.ring(c.add(0, -14, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 120 * k, 120 * k + 6,
                    0xFFFFFF, 1 - k, 0xFF30D0, 0, 0, 0);
            Draw.sphere(c, 70 * k, 0x2060FF, 0.3f * (1 - k));
        }
    }

    @SubscribeEvent
    public static void flash(RenderGuiEvent.Post e) {
        if (age < 0) return;
        float t = age + e.getPartialTick();
        float a = ramp(t, 455, 470) * (1 - ramp(t, 475, 520));
        var g = e.getGuiGraphics();
        float warm = ramp(t, 420, 460) * (1 - ramp(t, 500, 560));
        if (warm > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (warm * 80) << 24 | 0xFF7030);
        if (a > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (a * 255) << 24 | 0xFFF0FF);
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles e) {
        if (age < 0) return;
        float t = age + (float) e.getPartialTick();
        float s = 1.4f * ramp(t, 140, 450) * (1 - ramp(t, 480, 560));
        e.setYaw(e.getYaw() + (float) Math.sin(t * 2.3) * s);
        e.setPitch(e.getPitch() + (float) Math.sin(t * 3.1) * s * 0.6f);
        e.setRoll(e.getRoll() + (float) Math.sin(t * 1.7) * s);
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor e) {
        if (age < 0) return;
        float m = mood(age + (float) e.getPartialTick());
        e.setRed(e.getRed() * (1 - m) + 0.16f * m);
        e.setGreen(e.getGreen() * (1 - m) + 0.02f * m);
        e.setBlue(e.getBlue() * (1 - m) + 0.24f * m);
    }
}
