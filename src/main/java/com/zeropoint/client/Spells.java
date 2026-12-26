package com.zeropoint.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.zeropoint.Gate;
import com.zeropoint.Powers;
import com.zeropoint.ScepterItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/** Spell beams, the gate awakening, the open portal and the power selector. */
@Mod.EventBusSubscriber(modid = "zeropoint", value = Dist.CLIENT)
public class Spells {
    private static final int[] COLOURS = {0xFF7020, 0x3090FF, 0x30E080};
    private static final List<Beam> beams = new ArrayList<>();
    private static Vec3 gate, caster;
    private static int waking = -1, open;

    private static final class Beam {
        final int kind;
        final Vec3 from, to;
        int age;
        Beam(int kind, Vec3 from, Vec3 to) { this.kind = kind; this.from = from; this.to = to; }
    }

    public static void receive(int type, Vec3 a, Vec3 b) {
        if (type < 3) beams.add(new Beam(type, a, b));
        else if (type == 3) { caster = a; gate = b; waking = 0; }
        else { gate = b; open = 30; }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused()) return;
        if (mc.level == null) { beams.clear(); waking = -1; open = 0; return; }
        beams.removeIf(beam -> ++beam.age > 10);
        if (open > 0) open--;
        if (waking >= 0 && ++waking >= Gate.LENGTH) { waking = -1; open = 30; }
    }

    private static float ramp(float t, float a, float b) {
        float x = Math.max(0, Math.min(1, (t - a) / (b - a)));
        return x * x * (3 - 2 * x);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || (beams.isEmpty() && waking < 0 && open == 0)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        Draw.mat = pose.last().pose();
        Draw.buf = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);

        float time = mc.level.getGameTime() % 24000 + e.getPartialTick();
        if (gate != null && (waking >= 0 || open > 0)) {
            float size = waking >= 0 ? ramp(waking + e.getPartialTick(), 150, 195) : 1;
            portal(time, gate.subtract(cam), size);
        }
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        for (Beam beam : beams) {
            float fade = 1 - (beam.age + e.getPartialTick()) / 11f;
            Vec3 from = beam.from.subtract(cam), to = beam.to.subtract(cam);
            begin();
            strands(from, to, COLOURS[beam.kind], fade, time, 0.12);
            end();
        }
        if (waking >= 0) awaken(waking + e.getPartialTick(), time, cam);

        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void begin() { Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); }
    private static void end() { BufferUploader.drawWithShader(Draw.buf.end()); }

    /** A white core wrapped in two twisting coloured strands. */
    private static void strands(Vec3 from, Vec3 to, int colour, float a, float time, double width) {
        Vec3 dir = to.subtract(from), side = dir.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(dir).normalize();
        Draw.line(from, to, width * 2.2, colour, 0.45f * a);
        Draw.line(from, to, width * 0.5, 0xFFFFFF, a);
        int n = (int) Math.min(80, dir.length() * 3) + 2;
        for (int s = 0; s < 2; s++) {
            Vec3 prev = from;
            for (int i = 1; i <= n; i++) {
                double k = (double) i / n, q = k * dir.length() * 1.8 - time * 0.9 + s * Math.PI;
                double r = width * 4 * Math.sin(Math.PI * k);
                Vec3 p = from.add(dir.scale(k)).add(side.scale(Math.cos(q) * r)).add(up.scale(Math.sin(q) * r));
                Draw.line(prev, p, width * 0.45, colour, a);
                prev = p;
            }
        }
    }

    private static void portal(float time, Vec3 c, float size) {
        if (size <= 0.01f) return;
        Vec3 x = new Vec3(1, 0, 0), y = new Vec3(0, 1, 0);
        double r = 17.6 * size;
        RenderSystem.defaultBlendFunc();
        begin();
        Draw.ring(c, x, y, 0, r, 0x12042E, 0.96f, 0x3A1080, 0.96f, 0, 0);
        end();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        // a layer each side of the backdrop, so the portal shows from front and back
        for (double z : new double[]{0.15, -0.15}) {
            Vec3 p = c.add(0, 0, z);
            Sprites.quad(Sprites.DISC, p, x, y, r * 1.08, time * 0.03, 0xC080FF, 0.95f);
            Sprites.quad(Sprites.DISC, p, x, y, r * 0.8, -time * 0.047, 0x60A0FF, 0.7f);
            Sprites.quad(Sprites.LENS, p, x, y, r * 0.55, time * 0.02, 0xFFFFFF, 0.8f);
            Sprites.quad(Sprites.RUNES, p, x, y, r, -time * 0.008, 0xD090FF, 0.6f);
            Sprites.quad(Sprites.GLOW, p, x, y, r * 0.5 + Math.sin(time * 0.1), 0, 0xB070FF, 0.6f);
        }
    }

    private static void awaken(float t, float time, Vec3 cam) {
        Vec3 who = caster.subtract(cam), c = gate.subtract(cam);
        Vec3 view = who.normalize(), right = view.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(view);
        float fade = 1 - ramp(t, 170, 200);
        // the three crystals light one at a time and circle the caster
        for (int i = 0; i < 3; i++) {
            float lit = ramp(t, 10 + i * 20, 22 + i * 20) * fade;
            double q = i * 2.094 + t * 0.08;
            Vec3 orb = who.add(Math.cos(q) * 1.6, 0.6 + 0.2 * Math.sin(q * 2), Math.sin(q) * 1.6);
            Vec3 face = orb.normalize(), r = face.cross(new Vec3(0, 1, 0)).normalize(), u = r.cross(face);
            Sprites.quad(Sprites.GLOW, orb, r, u, 0.9, 0, COLOURS[i], lit);
            Sprites.quad(Sprites.RUNES, orb, r, u, 0.55, t * 0.05, COLOURS[i], lit);
        }
        float beam = ramp(t, 60, 80) * fade;
        if (beam > 0) {
            begin();
            for (int i = 0; i < 3; i++) strands(who.add(0, 0.8, 0), c.add((i - 1) * 0.7, 0, gate.z > caster.z ? -3.6 : 3.6), COLOURS[i], beam, time + i * 7, 0.16);
            end();
        }
        float spread = ramp(t, 85, 160) * fade;
        if (spread > 0) {
            Vec3 x = new Vec3(1, 0, 0), y = new Vec3(0, 1, 0), front = c.add(0, 0, gate.z > caster.z ? -4.3 : 4.3);
            Sprites.quad(Sprites.RUNES, front, x, y, 6 + 24 * ramp(t, 85, 160), t * 0.02, 0xC070FF, spread);
            Sprites.quad(Sprites.SIGIL, front, x, y, 3 + 16 * ramp(t, 100, 165), -t * 0.03, 0xFFB040, spread * 0.8f);
            begin();
            for (int i = 0; i < 24; i++) {
                double q = i * Math.PI / 12, len = 8 + 40 * ramp(t, 90 + i % 5 * 6, 160);
                Vec3 tip = Draw.at(front, x, y, q, len);
                Draw.line(Draw.at(front, x, y, q, 3), tip, 0.18, COLOURS[i % 3], spread * 0.8f);
            }
            end();
        }
        float burst = ramp(t, 155, 170) * (1 - ramp(t, 170, 198));
        Sprites.quad(Sprites.GLOW, c, right, up, 20 + 40 * burst, 0, 0xF0D0FF, burst);
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles e) {
        if (waking < 0) return;
        float t = waking + (float) e.getPartialTick();
        float s = 0.8f * ramp(t, 60, 160) * (1 - ramp(t, 165, 195));
        e.setRoll(e.getRoll() + (float) Math.sin(t * 2.1) * s);
        e.setPitch(e.getPitch() + (float) Math.sin(t * 2.9) * s * 0.5f);
    }

    /** Three squares showing which crystal the held scepter will use. */
    @SubscribeEvent
    public static void selector(RenderGuiEvent.Post e) {
        var player = Minecraft.getInstance().player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof ScepterItem)) return;
        var g = e.getGuiGraphics();
        int mode = ScepterItem.mode(player.getMainHandItem());
        int x = g.guiWidth() - 76, y = g.guiHeight() - 30;
        for (int i = 0; i < 3; i++) {
            int left = x + i * 24;
            g.fill(left - 2, y - 2, left + 18, y + 18, i == mode ? 0xFFFFFFFF : 0x80000000);
            g.fill(left, y, left + 16, y + 16, (i == mode ? 0xFF000000 : 0x70000000) | COLOURS[i]);
        }
        var font = Minecraft.getInstance().font;
        String label = Powers.NAMES[mode] + "  [" + Keys.CYCLE.getTranslatedKeyMessage().getString() + "]";
        g.drawString(font, label, g.guiWidth() - 6 - font.width(label), y - 13, 0xFFFFFF);
    }
}
