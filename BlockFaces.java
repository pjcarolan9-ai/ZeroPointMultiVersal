package com.zeropoint.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Copies the textured faces of real blocks so they can be moved and bent freely. */
final class BlockFaces {
    /** Four corners (x,y,z each) and their atlas coordinates, with the block's tint and face shading. */
    record Face(float[] xyz, float[] uv, int rgb) {}

    /** Adds the visible faces of one block, offset by (ox, oy, oz). cull skips faces buried against solid blocks. */
    static void add(List<Face> out, ClientLevel level, BlockState state, BlockPos pos,
                    float ox, float oy, float oz, boolean cull) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        RandomSource random = RandomSource.create();
        for (int i = 0; i <= Direction.values().length; i++) {
            Direction side = i < Direction.values().length ? Direction.values()[i] : null;
            if (cull && side != null && (side == Direction.DOWN || level.getBlockState(pos.relative(side)).canOcclude()))
                continue;
            random.setSeed(state.getSeed(pos));
            for (BakedQuad quad : model.getQuads(state, side, random)) {
                int[] data = quad.getVertices();
                float[] xyz = new float[12], uv = new float[8];
                for (int v = 0; v < 4; v++) {
                    xyz[v * 3] = Float.intBitsToFloat(data[v * 8]) + ox;
                    xyz[v * 3 + 1] = Float.intBitsToFloat(data[v * 8 + 1]) + oy;
                    xyz[v * 3 + 2] = Float.intBitsToFloat(data[v * 8 + 2]) + oz;
                    uv[v * 2] = Float.intBitsToFloat(data[v * 8 + 4]);
                    uv[v * 2 + 1] = Float.intBitsToFloat(data[v * 8 + 5]);
                }
                int tint = quad.isTinted()
                        ? Minecraft.getInstance().getBlockColors().getColor(state, level, pos, quad.getTintIndex()) : 0xFFFFFF;
                float shade = level.getShade(quad.getDirection(), true);
                int r = (int) ((tint >> 16 & 255) * shade), g = (int) ((tint >> 8 & 255) * shade), b = (int) ((tint & 255) * shade);
                out.add(new Face(xyz, uv, r << 16 | g << 8 | b));
            }
        }
    }

    static void vertex(Vec3 p, int rgb, float alpha, float u, float v) {
        Draw.buf.vertex(Draw.mat, (float) p.x, (float) p.y, (float) p.z)
                .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha)
                .uv(u, v).endVertex();
    }
}
