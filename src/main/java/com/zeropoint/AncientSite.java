package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/** The ancient portal site: one per world, its position and building progress are saved. */
public class AncientSite extends SavedData {
    int x, z, y, progress;
    boolean started, built;
    private Map.Entry<BlockPos, BlockState>[] plan;

    static AncientSite get(ServerLevel any) {
        ServerLevel over = any.getServer().overworld();
        return over.getDataStorage().computeIfAbsent(AncientSite::load, () -> {
            AncientSite s = new AncientSite();
            double angle = new Random(over.getSeed()).nextDouble() * Math.PI * 2;
            BlockPos spawn = over.getSharedSpawnPos();
            s.x = spawn.getX() + (int) (Math.cos(angle) * 350);
            s.z = spawn.getZ() + (int) (Math.sin(angle) * 350);
            s.setDirty();
            return s;
        }, "zeropoint_site");
    }

    private static AncientSite load(CompoundTag t) {
        AncientSite s = new AncientSite();
        s.x = t.getInt("x"); s.z = t.getInt("z"); s.y = t.getInt("y"); s.progress = t.getInt("progress");
        s.started = t.getBoolean("started"); s.built = t.getBoolean("built");
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("x", x); t.putInt("y", y); t.putInt("z", z); t.putInt("progress", progress);
        t.putBoolean("started", started); t.putBoolean("built", built);
        return t;
    }

    /** Called every tick while the site is unfinished and a player is near. */
    @SuppressWarnings("unchecked")
    void build(ServerLevel level) {
        if (!started) {
            level.getChunk(x >> 4, z >> 4);
            y = Math.max(level.getSeaLevel() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
            started = true;
        }
        if (plan == null) plan = design(new BlockPos(x, y, z)).entrySet().toArray(new Map.Entry[0]);
        for (int changed = 0, seen = 0; progress < plan.length && changed < 1500 && seen < 12000; progress++, seen++) {
            BlockPos p = plan[progress].getKey();
            if (level.getBlockState(p) != plan[progress].getValue()) {
                level.setBlock(p, plan[progress].getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                changed++;
            }
        }
        if (progress >= plan.length) { built = true; plan = null; }
        setDirty();
    }

    private static Map<BlockPos, BlockState> design(BlockPos o) {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        Random rand = new Random(o.asLong());
        BlockState air = Blocks.AIR.defaultBlockState(), brick = Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                cracked = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), tile = Blocks.DEEPSLATE_TILES.defaultBlockState(),
                dark = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), trim = Blocks.CHISELED_DEEPSLATE.defaultBlockState(),
                rune = ZeroPoint.RUNE.get().defaultBlockState(), crystal = ZeroPoint.VOID_CRYSTAL.get().defaultBlockState(),
                lamp = Blocks.SEA_LANTERN.defaultBlockState();
        // clear the air, lay a ringed plaza on solid foundations
        for (int dx = -34; dx <= 34; dx++) for (int dz = -34; dz <= 34; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > 34) continue;
            for (int h = 1; h <= 46; h++) set(m, o, dx, h, dz, air);
            int ring = (int) d;
            set(m, o, dx, 0, dz, ring == 12 || ring == 22 || ring == 32 ? rune : ring % 5 == 0 ? dark
                    : rand.nextInt(7) == 0 ? cracked : tile);
            for (int h = 1; h <= 8; h++) set(m, o, dx, -h, dz, brick);
        }
        // four hollow towers with floors, a spiral stair, windows and crystal spires
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int cx = sx * 20, cz = sz * 20;
            for (int h = 1; h <= 34; h++) {
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    boolean wall = d > 3.6 && d <= 4.8, window = h % 11 > 4 && h % 11 < 9 && (dx == 0 || dz == 0);
                    if (wall && !window) set(m, o, cx + dx, h, cz + dz,
                            h % 11 == 0 ? trim : rand.nextInt(9) == 0 ? cracked : brick);
                    else if (d <= 3.6 && h % 11 == 0) set(m, o, cx + dx, h, cz + dz, dark);
                    if (h % 11 == 0 && d > 4.8 && d <= 5.9) set(m, o, cx + dx, h, cz + dz, dark);
                }
                double q = h * Math.PI / 6;
                set(m, o, cx + (int) Math.round(Math.cos(q) * 2.6), h, cz + (int) Math.round(Math.sin(q) * 2.6), tile);
                if (h % 11 == 6) set(m, o, cx, h, cz, lamp);
            }
            for (int dz = -1; dz <= 1; dz++) for (int h = 1; h <= 3; h++) set(m, o, cx - sx * 4, h, cz + dz, air);
            for (int h = 0; h <= 10; h++) {
                double rr = 5.6 * (1 - h / 11.0);
                for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++)
                    if (Math.sqrt(dx * dx + dz * dz) <= rr) set(m, o, cx + dx, 35 + h, cz + dz, h % 4 == 0 ? rune : dark);
            }
            for (int h = 46; h <= 50; h++) set(m, o, cx, h, cz, crystal);
        }
        // arches joining the towers
        for (int i = -16; i <= 16; i++) {
            int h = 16 + (int) Math.round(9 * (1 - (i / 16.0) * (i / 16.0)));
            for (int side = -20; side <= 20; side += 40) for (int k = 0; k < 2; k++) {
                BlockState b = i % 8 == 0 ? rune : brick;
                set(m, o, i, h - k, side, b);
                set(m, o, side, h - k, i, b);
            }
        }
        // the dormant portal: a giant runed ring on a stepped dais
        for (int step = 1; step <= 3; step++)
            for (int dx = -14 + step; dx <= 14 - step; dx++) for (int dz = -8 + step * 2; dz <= 8 - step * 2; dz++)
                set(m, o, dx, step, dz, step == 3 ? dark : tile);
        for (int dx = -17; dx <= 17; dx++) for (int dy = -17; dy <= 17; dy++) {
            double d = Math.sqrt(dx * dx + dy * dy);
            int h = 18 + dy;
            if (h < 4 || d < 12.5 || d > 16.5) continue;
            for (int dz = -2; dz <= 2; dz++) {
                boolean face = Math.abs(dz) == 2;
                double angle = Math.atan2(dy, dx);
                BlockState b = d < 13.5 ? rune : face && Math.floorMod((int) Math.round(angle * 16 / Math.PI), 4) == 0 ? trim
                        : d > 15.5 ? dark : brick;
                if (!face || d > 13.5) set(m, o, dx, h, dz, b);
            }
        }
        for (int i = 0; i < 8; i++) {
            double q = i * Math.PI / 4;
            int cx = (int) Math.round(Math.cos(q) * 19), cy = 18 + (int) Math.round(Math.sin(q) * 19);
            if (cy > 5) for (int k = -2; k <= 2; k++) set(m, o, cx, cy + k, 0, crystal);
        }
        // floating rocks crowned with crystal, and standing stones around the plaza
        for (int i = 0; i < 10; i++) {
            double q = i * Math.PI / 5 + 0.3;
            int cx = (int) (Math.cos(q) * 29), cz = (int) (Math.sin(q) * 29), cy = 22 + rand.nextInt(18);
            for (int dy = -4; dy <= 0; dy++) for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                if (Math.sqrt(dx * dx + dz * dz) <= 3 + dy * 0.7) set(m, o, cx + dx, cy + dy, cz + dz, dy == 0 ? tile : dark);
            for (int k = 1; k <= 2 + rand.nextInt(3); k++) set(m, o, cx, cy + k, cz, crystal);
            int px = (int) (Math.cos(q) * 30), pz = (int) (Math.sin(q) * 30);
            for (int h = 1; h <= 5 + rand.nextInt(4); h++) set(m, o, px, h, pz, h == 3 ? rune : dark);
        }
        return m;
    }

    private static void set(Map<BlockPos, BlockState> m, BlockPos o, int dx, int dy, int dz, BlockState s) {
        m.put(o.offset(dx, dy, dz), s);
    }
}
