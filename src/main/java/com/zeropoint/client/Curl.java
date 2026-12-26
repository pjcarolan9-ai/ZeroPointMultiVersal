package com.zeropoint.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** A copy of the surrounding land that rolls up into the sky around the black hole. */
final class Curl {
    private static final double START = 46, END = 90, BEND = 40;
    private static final int STEP = 1;
    private static final List<Col> cols = new ArrayList<>();
    private static double base;

    private record Col(double dx, double dz, double height, int color, boolean water) {}
    /** A block face in hole-relative coordinates, with its violet tint already applied. */
    private static final List<BlockFaces.Face> faces = new ArrayList<>();

    static void scan(ClientLevel level, Vec3 hole) {
        cols.clear();
        faces.clear();
        base = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(hole.x), (int) Math.floor(hole.z));
        int hx = (int) Math.floor(hole.x), hz = (int) Math.floor(hole.z);
        List<BlockFaces.Face> found = new ArrayList<>();
        for (int ix = -(int) END; ix <= END; ix += STEP) for (int iz = -(int) END; iz <= END; iz += STEP) {
            double cx = hx + ix + 0.5 - hole.x, cz = hz + iz + 0.5 - hole.z, d = Math.sqrt(cx * cx + cz * cz);
            if (d < START || d > END) continue;
            int x = hx + ix, z = hz + iz;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (s.getFluidState().is(FluidTags.WATER) && s.is(Blocks.WATER)) {
                cols.add(new Col(cx, cz, y + 1 - base, level.getBiome(p).value().getWaterColor(), true));
                continue;
            }
            found.clear();
            // the surface block, anything exposed below it (cliffs, trunks), and plants on top
            int low = y;
            for (int[] n : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                low = Math.min(low, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x + n[0], z + n[1]));
            for (int by = y; by >= Math.max(low, y - 5); by--) {
                BlockPos q = new BlockPos(x, by, z);
                BlockFaces.add(found, level, level.getBlockState(q), q,
                        (float) (cx - 0.5), (float) (by - base), (float) (cz - 0.5), true);
            }
            BlockState plant = level.getBlockState(p.above());
            if (!plant.isAir() && plant.getFluidState().isEmpty())
                BlockFaces.add(found, level, plant, p.above(), (float) (cx - 0.5), (float) (y + 1 - base), (float) (cz - 0.5), false);
            float tint = 0.2f + 0.4f * (float) Math.min(1, (d - START) / 40);
            for (BlockFaces.Face f : found)
                faces.add(new BlockFaces.Face(f.xyz(), f.uv(), violet(f.rgb(), tint)));
        }
    }

    private static int violet(int rgb, float k) {
        int r = (int) ((rgb >> 16 & 255) * (1 - k) + 110 * k);
        int g = (int) ((rgb >> 8 & 255) * (1 - k) + 20 * k);
        int b = (int) ((rgb & 255) * (1 - k) + 190 * k);
        return r << 16 | g << 8 | b;
    }

    /** Bends one point given relative to the hole; neighbouring blocks therefore stay joined. */
    private static Vec3 warp(Vec3 centre, double x, double height, double z, float amount) {
        double d = Math.sqrt(x * x + z * z);
        return bend(centre, x / d, z / d, d - START, height, amount);
    }

    private static Vec3 bend(Vec3 centre, double ux, double uz, double s, double h, double amount) {
        double k = amount / BEND, a = s * k;
        double out = START + Math.sin(a) / k - h * Math.sin(a);
        double up = (1 - Math.cos(a)) / k + h * Math.cos(a);
        return centre.add(ux * out, up, uz * out);
    }

    /**
     * Solid pass using the real block textures. centre = hole position at ground height, relative to the camera.
     * Draws its own batch, so call it outside Draw batches.
     */
    static void land(Vec3 centre, float amount) {
        if (amount < 0.02f) return;
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (BlockFaces.Face f : faces)
            for (int v = 0; v < 4; v++)
                BlockFaces.vertex(warp(centre, f.xyz()[v * 3], f.xyz()[v * 3 + 1] + 0.03, f.xyz()[v * 3 + 2], amount),
                        f.rgb(), 1, f.uv()[v * 2], f.uv()[v * 2 + 1]);
        BufferUploader.drawWithShader(Draw.buf.end());
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    /**
     * Water as a continuous surface using the game's own animated water texture and biome colour.
     * Draws its own batch, so call it outside Draw batches.
     */
    static void water(Vec3 centre, float amount) {
        if (amount < 0.02f) return;
        TextureAtlasSprite tex = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(new ResourceLocation("block/water_still"));
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        Draw.buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        double h = STEP / 2.0;
        for (Col c : cols) {
            if (!c.water) continue;
            corner(centre, c, -h, -h, amount, tex.getU0(), tex.getV0());
            corner(centre, c, -h, h, amount, tex.getU0(), tex.getV1());
            corner(centre, c, h, h, amount, tex.getU1(), tex.getV1());
            corner(centre, c, h, -h, amount, tex.getU1(), tex.getV0());
        }
        BufferUploader.drawWithShader(Draw.buf.end());
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    private static void corner(Vec3 centre, Col c, double ox, double oz, float amount, float u, float v) {
        BlockFaces.vertex(warp(centre, c.dx + ox, c.height - 0.11, c.dz + oz, amount), c.color, 0.85f, u, v);
    }

    /** Additive pass: purple energy bands flowing over the curled surface. */
    static void veins(Vec3 centre, float amount, float t) {
        if (amount < 0.02f) return;
        for (int band = 0; band < 6; band++) {
            double s = ((band * 11 + 66 - (t * 0.35) % 66) % 66);
            Vec3 prev = null;
            for (int i = 0; i <= 120; i++) {
                double a = Math.PI * 2 * i / 120;
                double wobble = Math.sin(a * 9 + band * 2 + t * 0.05) * 2.5;
                Vec3 p = bend(centre, Math.cos(a), Math.sin(a), Math.max(0, s + wobble), 3.5, amount);
                if (prev != null) {
                    Draw.line(prev, p, 0.9, 0x8010FF, 0.22f * amount / 2);
                    Draw.line(prev, p, 0.18, 0xF070FF, 0.8f * amount / 2);
                }
                prev = p;
            }
        }
    }
}
