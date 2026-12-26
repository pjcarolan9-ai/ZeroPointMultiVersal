package com.zeropoint;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import java.util.Random;

/** Endless floating islands with glowing lakes, reeds, crystals, star trees and drifting rocks. */
public class IslandFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CELL = 64;

    public IslandFeature(Codec<NoneFeatureConfiguration> codec) { super(codec); }

    private record Island(int x, int y, int z, int radius, double phase) {}

    private static Island island(long seed, int gx, int gz) {
        Random r = new Random(seed ^ (gx * 341873128712L + gz * 132897987541L));
        if (r.nextFloat() > 0.7f) return null;
        Island i = new Island(gx * CELL + 16 + r.nextInt(32), 68 + r.nextInt(65), gz * CELL + 16 + r.nextInt(32),
                11 + r.nextInt(18), r.nextDouble() * 6.28);
        // keep clear of the landmarks
        for (int[] mark : Universe.KEEP_CLEAR)
            if (Math.hypot(i.x - mark[0], i.z - mark[1]) < mark[2] + i.radius) return null;
        return i;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        long seed = level.getSeed();
        int startX = context.origin().getX() & ~15, startZ = context.origin().getZ() & ~15;
        BlockState stone = ZeroPoint.ZERO_STONE.get().defaultBlockState(), turf = ZeroPoint.ZERO_GRASS.get().defaultBlockState(),
                reed = ZeroPoint.GLOW_REED.get().defaultBlockState(), crystal = ZeroPoint.VOID_CRYSTAL.get().defaultBlockState(),
                water = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Random random = new Random(seed ^ (startX * 49632L + startZ * 325176L));
        for (int x = startX; x < startX + 16; x++) for (int z = startZ; z < startZ + 16; z++) {
            int cellX = Math.floorDiv(x, CELL), cellZ = Math.floorDiv(z, CELL);
            for (int gx = cellX - 1; gx <= cellX + 1; gx++) for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
                Island i = island(seed, gx, gz);
                if (i == null) continue;
                double dx = x - i.x, dz = z - i.z, angle = Math.atan2(dz, dx);
                double edge = i.radius * (1 + 0.16 * Math.sin(angle * 3 + i.phase) + 0.08 * Math.sin(angle * 7 - i.phase));
                double d = Math.hypot(dx, dz);
                if (d >= edge) continue;
                double t = 1 - d / edge;
                boolean lake = i.radius > 17 && d < i.radius * 0.3;
                double hills = d < i.radius * 0.45 ? 0 : (Math.sin(x * 0.23 + i.phase) + Math.sin(z * 0.19)) * 1.3;
                int top = i.y + (int) Math.max(0, hills);
                int depth = (int) (i.radius * 0.95 * Math.pow(t, 0.8) + random.nextInt(3)) + 2;
                for (int y = top - depth; y < top; y++) level.setBlock(p.set(x, y, z), stone, 2);
                if (lake) {
                    level.setBlock(p.set(x, top, z), water, 2);
                } else {
                    level.setBlock(p.set(x, top, z), turf, 2);
                    float roll = random.nextFloat();
                    if (roll < 0.07f) level.setBlock(p.set(x, top + 1, z), reed, 2);
                    else if (roll < 0.074f) level.setBlock(p.set(x, top + 1, z), crystal, 2);
                }
                if (t > 0.6 && random.nextFloat() < 0.01f)          // crystals hanging under the island
                    level.setBlock(p.set(x, top - depth - 1, z), crystal, 2);
            }
        }
        // star trees: fixed spots on each island, grown by the chunk that holds the trunk
        int cellX = Math.floorDiv(startX, CELL), cellZ = Math.floorDiv(startZ, CELL);
        for (int gx = cellX - 1; gx <= cellX + 1; gx++) for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
            Island i = island(seed, gx, gz);
            if (i == null) continue;
            for (int n = 0; n < i.radius / 6; n++) {
                double q = i.phase + n * 2.4, r = i.radius * (0.45 + 0.08 * (n % 3));
                int x = i.x + (int) (Math.cos(q) * r), z = i.z + (int) (Math.sin(q) * r);
                if (x < startX || x >= startX + 16 || z < startZ || z >= startZ + 16) continue;
                if (n % 2 == 0) tree(level, p, x, i.y, z, 4 + n % 4);
                else mushroom(level, p, x, i.y, z, 6 + (n * 3 + i.radius) % 7);
            }
        }
        // old ruins at the heart of some islands, and vines of light beneath them
        for (int gx = cellX - 1; gx <= cellX + 1; gx++) for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
            Island i = island(seed, gx, gz);
            if (i == null) continue;
            if (i.radius <= 17 && (i.x + i.z) % 2 == 0 && i.x >= startX && i.x < startX + 16
                    && i.z >= startZ && i.z < startZ + 16) ruin(level, p, i);
            for (int n = 0; n < 9; n++) {
                double q = i.phase + n * 0.7, r = i.radius * (0.3 + 0.06 * n);
                int x = i.x + (int) (Math.cos(q) * r), z = i.z + (int) (Math.sin(q) * r);
                if (x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16) vine(level, p, x, i.y, z, 3 + n % 6);
            }
        }
        // drifting rocks between the islands
        for (int n = 0; n < 2; n++) {
            if (random.nextFloat() > 0.18f) continue;
            int x = startX + 5 + random.nextInt(6), y = 50 + random.nextInt(120), z = startZ + 5 + random.nextInt(6);
            if (Math.hypot(x, z) < 90) continue;
            int size = 2 + random.nextInt(3);
            for (int a = -size; a <= size; a++) for (int b = -size; b <= 0; b++) for (int c = -size; c <= size; c++)
                if (a * a + b * b * 2 + c * c <= size * size)
                    level.setBlock(p.set(x + a, y + b, z + c), b == 0 ? turf : stone, 2);
            level.setBlock(p.set(x, y + 1, z), crystal, 2);
        }
        return true;
    }

    private static void tree(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int ground, int z, int height) {
        int base = ground;
        while (base < ground + 6 && !level.getBlockState(p.set(x, base + 1, z)).canBeReplaced()) base++;
        BlockState trunk = Blocks.STRIPPED_WARPED_HYPHAE.defaultBlockState(), leaves = ZeroPoint.STAR_LEAVES.get().defaultBlockState();
        for (int y = 1; y <= height; y++) level.setBlock(p.set(x, base + y, z), trunk, 2);
        for (int a = -3; a <= 3; a++) for (int b = -2; b <= 2; b++) for (int c = -3; c <= 3; c++)
            if (a * a + b * b * 2 + c * c <= 11 && level.getBlockState(p.set(x + a, base + height + b, z + c)).isAir())
                level.setBlock(p, leaves, 2);
    }

    private static void mushroom(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int ground, int z, int height) {
        int base = ground;
        while (base < ground + 6 && !level.getBlockState(p.set(x, base + 1, z)).canBeReplaced()) base++;
        BlockState stem = ZeroPoint.GLOW_STEM.get().defaultBlockState(), cap = ZeroPoint.GLOW_CAP.get().defaultBlockState();
        for (int y = 1; y <= height; y++) level.setBlock(p.set(x, base + y, z), stem, 2);
        int wide = 3 + height / 5;
        for (int a = -wide; a <= wide; a++) for (int c = -wide; c <= wide; c++) {
            double d = Math.sqrt(a * a + c * c);
            if (d > wide + 0.3) continue;
            int y = base + height + (d < wide * 0.5 ? 2 : d < wide * 0.82 ? 1 : 0);
            level.setBlock(p.set(x + a, y, z + c), cap, 2);
        }
    }

    /** Finds the underside of an island and lets a thread of light hang from it. */
    private static void vine(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int top, int z, int length) {
        int y = top - 1;
        while (y > top - 36 && !level.getBlockState(p.set(x, y, z)).isAir()) y--;
        if (y <= top - 36 || level.getBlockState(p.set(x, y + 1, z)).isAir()) return;
        for (int k = 0; k < length; k++) level.setBlock(p.set(x, y - k, z), Blocks.CHAIN.defaultBlockState(), 2);
        level.setBlock(p.set(x, y - length, z), ZeroPoint.GLOW_CAP.get().defaultBlockState(), 2);
    }

    /** A broken ring of pillars around a memory stone. */
    private static void ruin(WorldGenLevel level, BlockPos.MutableBlockPos p, Island i) {
        int ground = i.y;
        while (ground < i.y + 6 && !level.getBlockState(p.set(i.x, ground + 1, i.z)).canBeReplaced()) ground++;
        for (int n = 0; n < 8; n++) {
            double q = n * Math.PI / 4 + i.phase;
            int x = i.x + (int) Math.round(Math.cos(q) * 5), z = i.z + (int) Math.round(Math.sin(q) * 5);
            int height = 1 + Math.floorMod(n * 5 + i.x, 6);
            for (int y = -2; y <= height; y++) level.setBlock(p.set(x, ground + y, z), Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
            if (height > 4) level.setBlock(p.set(x, ground + height + 1, z), ZeroPoint.VOID_CRYSTAL.get().defaultBlockState(), 2);
        }
        level.setBlock(p.set(i.x, ground + 1, i.z), Blocks.PURPUR_PILLAR.defaultBlockState(), 2);
        level.setBlock(p.set(i.x, ground + 2, i.z), ZeroPoint.MEMORY.get().defaultBlockState(), 2);
    }
}
