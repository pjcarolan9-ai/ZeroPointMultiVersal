package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;

/** The Zero Point Universe: travelling there and back, and its landmarks. */
@Mod.EventBusSubscriber(modid = ZeroPoint.ID)
public class Universe {
    public static final ResourceKey<Level> KEY =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ZeroPoint.ID, "zero_point"));
    /** x, z, radius of places where random islands must not grow. */
    static final int[][] KEEP_CLEAR = {{0, 0, 62}, {230, 40, 55}, {-190, 160, 55}};
    private static final BlockPos ARRIVAL = new BlockPos(0, 100, 0);
    private static final BlockPos[] PLACES = {new BlockPos(230, 100, 40), new BlockPos(-190, 108, 160)};
    private static final String[] BUILDS = {"library", "temple"};
    private static final Vec3 RETURN_GATE = new Vec3(0.5, 128.5, -29.5);

    private static class Marks extends SavedData {
        boolean arrival;
        int[] progress = new int[2];

        static Marks get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(tag -> {
                Marks m = new Marks();
                m.arrival = tag.getBoolean("arrival");
                if (tag.getIntArray("progress").length == 2) m.progress = tag.getIntArray("progress");
                return m;
            }, Marks::new, "zeropoint_landmarks_v2");
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("arrival", arrival);
            tag.putIntArray("progress", progress);
            return tag;
        }
    }

    static boolean inRing(ServerPlayer p, Vec3 centre) {
        return Math.abs(p.getZ() - centre.z) < 1.8 && p.position().add(0, 1, 0).distanceTo(centre) < 17.8;
    }

    static void enter(ServerPlayer p) {
        ServerLevel there = p.server.getLevel(KEY);
        if (there == null) {
            p.displayClientMessage(Component.literal("The Zero Point Universe is missing from this world."), false);
            return;
        }
        Marks marks = Marks.get(there);
        if (!marks.arrival) {                       // the landing island is built at once, before anyone stands on it
            Blueprint island = Blueprint.get("arrival");
            for (int step = 0; step >= 0; ) step = island.build(there, ARRIVAL, step);
            marks.arrival = true;
            marks.setDirty();
        }
        p.teleportTo(there, 0.5, 101.2, 30.5, 180f, -12f);
        p.resetFallDistance();
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Towers to the east. A temple to the south-west.")));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("The Zero Point Universe")));
        there.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.7f, 0.6f);
    }

    private static void leave(ServerPlayer p) {
        ServerLevel over = p.server.overworld();
        AncientSite site = AncientSite.get(over);
        p.teleportTo(over, site.x + 0.5, site.y + 1.2, site.z + 26.5, 180f, -15f);
        p.resetFallDistance();
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level) || level.dimension() != KEY
                || level.players().isEmpty()) return;
        for (ServerPlayer p : new ArrayList<>(level.players())) {
            if (inRing(p, RETURN_GATE)) { leave(p); continue; }
            if (p.getY() < -10) {                    // the void gives you back
                p.teleportTo(level, 0.5, 101.2, 30.5, 180f, 0f);
                p.resetFallDistance();
                continue;
            }
            if (level.getGameTime() % 10 == 0) Net.fxTo(p, 4, RETURN_GATE, RETURN_GATE);
        }
        Marks marks = Marks.get(level);
        for (int i = 0; i < PLACES.length; i++) {
            if (marks.progress[i] < 0) continue;
            BlockPos at = PLACES[i];
            if (level.players().stream().noneMatch(p -> Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) < 260)) continue;
            marks.progress[i] = Blueprint.get(BUILDS[i]).build(level, at, marks.progress[i]);
            marks.setDirty();
            break;
        }
    }
}
