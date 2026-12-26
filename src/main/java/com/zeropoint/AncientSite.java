package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.Random;

/** The Great Gate: one per world, its position and building progress are saved. */
public class AncientSite extends SavedData {
    int x, z, y, progress;
    boolean started, built, active;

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
        s.started = t.getBoolean("started"); s.built = t.getBoolean("built"); s.active = t.getBoolean("active");
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("x", x); t.putInt("y", y); t.putInt("z", z); t.putInt("progress", progress);
        t.putBoolean("started", started); t.putBoolean("built", built); t.putBoolean("active", active);
        return t;
    }

    static int ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return Math.max(level.getSeaLevel() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
    }

    /** Called every tick while the gate is unfinished and a player is near. */
    void build(ServerLevel level) {
        if (!started) {
            y = ground(level, x, z);
            started = true;
        }
        progress = Blueprint.get("gate").build(level, new BlockPos(x, y, z), progress);
        if (progress < 0) built = true;
        setDirty();
    }
}
