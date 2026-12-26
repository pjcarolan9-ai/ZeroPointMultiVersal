package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.Random;

/** Three shrines around the gate, each built once per world when a player draws near. */
public class Shrines extends SavedData {
    private int built;   // one bit per shrine

    static BlockPos place(AncientSite site, int kind) {
        double q = Math.PI / 2 + kind * Math.PI * 2 / 3;
        return new BlockPos(site.x + (int) (Math.cos(q) * 110), 0, site.z + (int) (Math.sin(q) * 110));
    }

    static void tick(ServerLevel level, AncientSite site) {
        Shrines data = level.getDataStorage().computeIfAbsent(tag -> {
            Shrines s = new Shrines();
            s.built = tag.getInt("built");
            return s;
        }, Shrines::new, "zeropoint_shrines");
        for (int kind = 0; kind < 3; kind++) {
            if ((data.built & 1 << kind) != 0) continue;
            BlockPos p = place(site, kind);
            boolean near = level.players().stream().anyMatch(pl -> Math.hypot(pl.getX() - p.getX(), pl.getZ() - p.getZ()) < 90);
            if (!near) continue;
            level.getChunk(p.getX() >> 4, p.getZ() >> 4);
            int y = Math.max(level.getSeaLevel() + 1,
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()));
            build(level, new BlockPos(p.getX(), y, p.getZ()), kind);
            data.built |= 1 << kind;
            data.setDirty();
            return;
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("built", built);
        return tag;
    }

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        if (level.getBlockState(p) != s) level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void build(ServerLevel level, BlockPos o, int kind) {
        BlockState floor = (kind == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : kind == 1 ? Blocks.DEEPSLATE_TILES
                : Blocks.MOSS_BLOCK).defaultBlockState();
        BlockState rim = (kind == 0 ? Blocks.MAGMA_BLOCK : kind == 1 ? ZeroPoint.RUNE.get()
                : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 12) continue;
            for (int h = 0; h <= 32; h++) set(level, o.offset(x, h, z), Blocks.AIR.defaultBlockState());
            set(level, o.offset(x, -1, z), d > 10.5 ? rim : floor);
            for (int h = 2; h <= 7; h++) set(level, o.offset(x, -h, z), Blocks.STONE_BRICKS.defaultBlockState());
        }
        if (kind == 0) {                                        // braziers on basalt pillars
            for (int i = 0; i < 6; i++) {
                double q = i * Math.PI / 3;
                BlockPos base = o.offset((int) Math.round(Math.cos(q) * 10), 0, (int) Math.round(Math.sin(q) * 10));
                for (int h = 0; h < 6; h++) set(level, base.above(h), Blocks.POLISHED_BASALT.defaultBlockState());
                set(level, base.above(6), Blocks.SHROOMLIGHT.defaultBlockState());
            }
            set(level, o, ZeroPoint.EMBER_ALTAR.get().defaultBlockState());
        } else if (kind == 1) {                                 // a spiral of floating steps to a high altar
            for (int i = 0; i < 24; i++) {
                double q = i * 0.45;
                BlockPos step = o.offset((int) Math.round(Math.cos(q) * 8), i, (int) Math.round(Math.sin(q) * 8));
                for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++)
                    set(level, step.offset(x, 0, z), (i % 6 == 5 ? ZeroPoint.VOID_CRYSTAL.get() : ZeroPoint.RUNE.get()).defaultBlockState());
            }
            double q = 24 * 0.45;
            BlockPos top = o.offset((int) Math.round(Math.cos(q) * 8), 24, (int) Math.round(Math.sin(q) * 8));
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                set(level, top.offset(x, 0, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
            set(level, top.above(), ZeroPoint.RIFT_ALTAR.get().defaultBlockState());
        } else {                                                // four pillars of different heights
            int[] heights = {1, 2, 3, 4};
            Random rand = new Random(o.asLong());
            for (int i = 3; i > 0; i--) { int j = rand.nextInt(i + 1), t = heights[i]; heights[i] = heights[j]; heights[j] = t; }
            int[][] spots = {{6, 0}, {0, 6}, {-6, 0}, {0, -6}};
            for (int i = 0; i < 4; i++) {
                BlockPos base = o.offset(spots[i][0], 0, spots[i][1]);
                for (int h = 0; h < heights[i]; h++) set(level, base.above(h), Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
                set(level, base.above(heights[i]), ZeroPoint.GLYPH.get().defaultBlockState());
            }
            for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                for (int h = 0; h < 5; h++) set(level, o.offset(sx * 7, h, sz * 7), Blocks.MANGROVE_LOG.defaultBlockState());
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                    if (Math.abs(x) + Math.abs(z) < 4)
                        set(level, o.offset(sx * 7 + x, 5, sz * 7 + z), Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            }
            set(level, o, ZeroPoint.GENESIS_ALTAR.get().defaultBlockState());
        }
    }
}
