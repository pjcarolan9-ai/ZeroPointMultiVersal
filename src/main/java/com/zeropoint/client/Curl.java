package com.zeropoint.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** A copy of the surrounding land that rolls up into the sky around the black hole. */
final class Curl {
    private static final double START = 46, END = 112, BEND = 34;
    private static final int STEP = 3;
    private static final List<Col> cols = new ArrayList<>();
    private static double base;

    private record Col(double dx, double dz, double dist, double height, int color) {}

    static void scan(ClientLevel level, Vec3 hole) {
        cols.clear();
        base = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(hole.x), (int) Math.floor(hole.z));
        for (int ix = -(int) END; ix <= END; ix += STEP) for (int iz = -(int) END; iz <= END; iz += STEP) {
            double d = Math.sqrt(ix * ix + iz * iz);
            if (d < START || d > END) continue;
            int x = (int) Math.floor(hole.x) + ix, z = (int) Math.floor(hole.z) + iz;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            int color = s.getMapColor(level, p).col;
            if (s.is(Blocks.GRASS_BLOCK)) color = 0x5E9D34;
            if (s.is(Blocks.WATER)) color = 0x2F5FC4;
            cols.add(new Col(ix, iz, d, y + 1 - base, color));
        }
    }

    private static Vec3 bend(Vec3 centre, double ux, double uz, double s, double h, double amount) {
        double k = amount / BEND, a = s * k;
        double out = START + Math.sin(a) / k - h * Math.sin(a);
        double up = (1 - Math.cos(a)) / k + h * Math.cos(a);
        return centre.add(ux * out, up, uz * out);
    }

    /** Solid pass. centre = hole position at ground height, relative to the camera. */
    static void land(Vec3 centre, float amount) {
        if (amount < 0.02f) return;
        for (Col c : cols) {
            double ux = c.dx / c.dist, uz = c.dz / c.dist, s = c.dist - START;
            Vec3 p = bend(centre, ux, uz, s, c.height - 0.6, amount);
            // violet tint deepens higher up the curl
            float tint = 0.25f + 0.5f * (float) Math.min(1, s / 55);
            int r = (int) (((c.color >> 16) & 255) * (1 - tint) + 60 * tint);
            int g = (int) (((c.color >> 8) & 255) * (1 - tint) + 8 * tint);
            int b = (int) ((c.color & 255) * (1 - tint) + 110 * tint);
            Draw.cube(p, 1.7, (c.dx * 7 + c.dz) % 5 * 0.04, r << 16 | g << 8 | b, 1);
        }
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
