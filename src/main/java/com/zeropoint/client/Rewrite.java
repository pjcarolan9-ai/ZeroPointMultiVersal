package com.zeropoint.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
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
    private static final List<Debris> debris = new ArrayList<>();

    private record Debris(Vec3 from, int color, double size, double delay, double phase) {}

    public static void start(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        world = mc.level;
        hole = at;
        age = 0;
        debris.clear();
        Curl.scan(world, at);
        Random r = new Random();
        for (int i = 0; i < 700; i++) {
            double ang = r.nextDouble() * Math.PI * 2, d = 5 + r.nextDouble() * 48;
            int x = (int) Math.floor(at.x + Math.cos(ang) * d), z = (int) Math.floor(at.z + Math.sin(ang) * d);
            BlockPos p = new BlockPos(x, world.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            BlockState s = world.getBlockState(p);
            if (s.isAir()) continue;
            int color = s.getMapColor(world, p).col;
            if (s.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) color = 0x5E9D34;
            debris.add(new Debris(Vec3.atCenterOf(p), color, 0.25 + r.nextDouble() * 0.6, r.nextDouble(), r.nextDouble() * 6.28));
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
        if (mc.level != world) { age = -1; return; }
        if (age == 1) sound(SoundEvents.BEACON_ACTIVATE, 1f, 0.5f);
        if (age == 60) sound(SoundEvents.WARDEN_SONIC_CHARGE, 1f, 0.5f);
        if (age == 120) sound(SoundEvents.END_PORTAL_SPAWN, 0.8f, 0.6f);
        if (age > 160 && age < 460 && age % 12 == 0) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.5f);
        if (age == 470) sound(SoundEvents.GENERIC_EXPLODE, 1f, 0.5f);
        if (++age >= LENGTH) age = -1;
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

        // nebula sky, then solid debris
        RenderSystem.depthMask(false);
        RenderSystem.defaultBlendFunc();
        begin(); nebula(t); end();
        RenderSystem.depthMask(true);
        begin(); debris(t, cam, c); end();
        float curl = 2.0f * ramp(t, 100, 330) * (1 - ramp(t, 470, 560));
        Vec3 floor = new Vec3(hole.x, world.getHeight(Heightmap.Types.MOTION_BLOCKING,
                (int) Math.floor(hole.x), (int) Math.floor(hole.z)), hole.z).subtract(cam);
        begin(); Curl.land(floor, curl); end();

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
        sigil(t, cam);
        if (r > 0.05) blackHole(t, c, r);
        burst(t, c);
        Curl.veins(floor, curl, t);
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

    private static void nebula(float t) {
        float m = mood(t);
        double r = skyRadius();
        int n = 64, h = 36;
        for (int j = 0; j < h; j++) for (int i = 0; i < n; i++) {
            int[][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
            for (int[] k : corners) {
                Vec3 p = Draw.point(Vec3.ZERO, r, k[0], k[1], n, h);
                Vec3 d = p.scale(1 / r);
                double a = Math.sin(d.x * 4 + Math.sin(d.y * 5 + t * 0.01) * 2) * Math.sin(d.z * 3 + Math.sin(d.x * 6) * 1.5);
                double b = Math.sin(d.y * 7 + d.z * 4 - t * 0.008) * Math.sin(d.x * 5 + d.y * 3);
                int red = (int) (14 + 150 * Math.max(0, a)), green = (int) (4 + 30 * Math.max(0, b));
                int blue = (int) (40 + 100 * Math.max(0, a) + 140 * Math.max(0, b));
                Draw.v(p, Math.min(255, red) << 16 | green << 8 | Math.min(255, blue), 0.95f * m);
            }
        }
    }

    private static void stars(float t) {
        float m = mood(t);
        double r = skyRadius() * 0.98;
        Random rand = new Random(7);
        for (int i = 0; i < 900; i++) {
            Vec3 d = new Vec3(rand.nextGaussian(), rand.nextGaussian(), rand.nextGaussian()).normalize();
            Vec3 u = d.cross(new Vec3(0.3, 1, 0.2)).normalize(), w = d.cross(u);
            double s = r * (0.001 + rand.nextDouble() * 0.0025);
            Vec3 p = d.scale(r);
            Draw.quad(p.add(u.scale(s)), p.add(w.scale(s)), p.subtract(u.scale(s)), p.subtract(w.scale(s)),
                    0xFFFFFF, m, 0xC9B0FF, m);
        }
    }

    private static void debris(float t, Vec3 cam, Vec3 c) {
        for (Debris d : debris) {
            float k = ramp(t, 140 + (float) d.delay * 180, 300 + (float) d.delay * 165);
            if (k <= 0 || k >= 1) continue;
            Vec3 off = d.from.subtract(hole);
            double turn = k * k * 7, keep = 1 - k * k;
            Vec3 p = new Vec3(off.x * Math.cos(turn) - off.z * Math.sin(turn), off.y,
                              off.x * Math.sin(turn) + off.z * Math.cos(turn)).scale(keep);
            p = p.add(0, Math.sin(k * Math.PI) * 10, 0);
            Draw.cube(c.add(p), d.size * (1 - 0.6 * k), d.phase + k * 9, d.color, 1);
        }
    }

    private static void blackHole(float t, Vec3 c, double r) {
        double spin = t * 0.12;
        Vec3 view = c.normalize();
        Vec3 right = view.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(view);
        // tilted accretion disc: white-hot, orange, magenta, violet
        Vec3 u = right, w = view.scale(0.96).add(up.scale(0.28)).normalize();
        Draw.ring(c, u, w, r * 1.15, r * 1.5, 0xFFF4DD, 1f, 0xFFA030, 0.9f, spin * 2, 1);
        Draw.ring(c, u, w, r * 1.5, r * 2.4, 0xFFA030, 0.9f, 0xE0309A, 0.55f, spin * 1.4, 2);
        Draw.ring(c, u, w, r * 2.4, r * 4.2, 0xE0309A, 0.55f, 0x3A10C0, 0f, spin, 3);
        // lensed halo facing the viewer
        Draw.ring(c, right, up, r * 1.0, r * 1.09, 0xFFFFFF, 1f, 0xFFD080, 0.9f, spin, 0);
        Draw.ring(c, right, up, r * 1.09, r * 1.75, 0xFF9030, 0.75f, 0x9020FF, 0f, spin * 1.7, 4);
        // streams being pulled in
        for (int s = 0; s < 14; s++) {
            Vec3 prev = null;
            for (int i = 0; i <= 30; i++) {
                double k = i / 30.0, ang = s * 0.449 + k * 4 + spin;
                Vec3 p = Draw.at(c, u, w, ang, r * (8 - 6.8 * k)).add(up.scale(Math.sin(s * 2.1) * r * 2 * (1 - k)));
                float pulse = (float) (0.3 + 0.7 * Math.pow(Math.max(0, Math.sin(k * 9 - t * 0.35 + s)), 3));
                if (prev != null) Draw.line(prev, p, r * 0.035, s % 2 == 0 ? 0xC040FF : 0xFFB060, (float) k * pulse);
                prev = p;
            }
        }
    }

    private static void rune(Vec3 c, Vec3 u, Vec3 w, double r, double spin, int glyphs, int rgb, float a) {
        Draw.ring(c, u, w, r, r * 1.015, rgb, a, rgb, a, 0, 0);
        Draw.ring(c, u, w, r * 1.14, r * 1.155, rgb, a, rgb, a, 0, 0);
        Random rand = new Random(glyphs);
        for (int i = 0; i < glyphs; i++) {
            double t = spin + Math.PI * 2 * i / glyphs, step = Math.PI / glyphs * 0.5;
            Vec3 prev = Draw.at(c, u, w, t - step, r * (1.03 + 0.09 * rand.nextDouble()));
            for (int s = 0; s < 3; s++) {
                Vec3 next = Draw.at(c, u, w, t - step + step * rand.nextDouble() * 2, r * (1.03 + 0.09 * rand.nextDouble()));
                Draw.line(prev, next, r * 0.005, rgb, a);
                prev = next;
            }
        }
    }

    /** Magic circle on the ground beneath the event. */
    private static void sigil(float t, Vec3 cam) {
        float a = ramp(t, 30, 90) * (1 - ramp(t, 440, 480));
        if (a <= 0) return;
        int ground = world.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(hole.x), (int) Math.floor(hole.z));
        Vec3 g = new Vec3(hole.x, ground + 0.3, hole.z).subtract(cam);
        Vec3 x = new Vec3(1, 0, 0), z = new Vec3(0, 0, 1);
        double r = 24 * ramp(t, 30, 140), spin = t * 0.01;
        rune(g, x, z, r, spin, 40, 0xC040FF, a);
        Draw.ring(g, x, z, r * 0.62, r * 0.64, 0xFF50C0, a, 0xFF50C0, a, 0, 0);
        for (int i = 0; i < 7; i++)
            Draw.line(Draw.at(g, x, z, spin + i * 0.8976, r), Draw.at(g, x, z, spin + (i + 3) * 0.8976, r), 0.12, 0xB040FF, a);
    }

    /** Opening beam, then the final shockwave and blue-edged rift sphere. */
    private static void burst(float t, Vec3 c) {
        var p = Minecraft.getInstance().player;
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (p != null && t > 30 && t < 150) {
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
