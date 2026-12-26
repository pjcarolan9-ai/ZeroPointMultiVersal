package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** The three far-off sanctums, each built once per world when a player draws near. */
public class Shrines extends SavedData {
    private static final String[] BUILDS = {"ember", "rift", "genesis"};
    private int[] y = new int[3], progress = new int[3];
    private int started, built;   // one bit per sanctum

    static BlockPos place(AncientSite site, int kind) {
        double q = Math.PI / 2 + kind * Math.PI * 2 / 3;
        return new BlockPos(site.x + (int) (Math.cos(q) * 600), 0, site.z + (int) (Math.sin(q) * 600));
    }

    private static Shrines load(CompoundTag tag) {
        Shrines s = new Shrines();
        if (tag.getIntArray("y").length == 3) s.y = tag.getIntArray("y");
        if (tag.getIntArray("progress").length == 3) s.progress = tag.getIntArray("progress");
        s.started = tag.getInt("started");
        s.built = tag.getInt("built");
        return s;
    }

    static void tick(ServerLevel level, AncientSite site) {
        Shrines data = level.getDataStorage().computeIfAbsent(Shrines::load, Shrines::new, "zeropoint_sanctums");
        for (int kind = 0; kind < 3; kind++) {
            if ((data.built & 1 << kind) != 0) continue;
            BlockPos p = place(site, kind);
            boolean near = level.players().stream().anyMatch(pl -> Math.hypot(pl.getX() - p.getX(), pl.getZ() - p.getZ()) < 150);
            if (!near) continue;
            if ((data.started & 1 << kind) == 0) {
                data.y[kind] = AncientSite.ground(level, p.getX(), p.getZ());
                data.started |= 1 << kind;
            }
            data.progress[kind] = Blueprint.get(BUILDS[kind]).build(level,
                    new BlockPos(p.getX(), data.y[kind], p.getZ()), data.progress[kind]);
            if (data.progress[kind] < 0) data.built |= 1 << kind;
            data.setDirty();
            return;
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putIntArray("y", y);
        tag.putIntArray("progress", progress);
        tag.putInt("started", started);
        tag.putInt("built", built);
        return tag;
    }
}
