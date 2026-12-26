package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/** The three shard challenges. */
@Mod.EventBusSubscriber(modid = ZeroPoint.ID)
public class Trials {
    private static final List<Battle> battles = new ArrayList<>();

    private static final class Battle {
        final ServerPlayer player;
        final ServerLevel level;
        final BlockPos altar;
        final List<Mob> mobs = new ArrayList<>();
        int wave;
        Battle(ServerPlayer player, BlockPos altar) { this.player = player; this.level = player.serverLevel(); this.altar = altar; }
    }

    static boolean claimed(ServerPlayer p, int kind) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("zpShard" + kind);
    }

    private static void say(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), false); }

    static void altar(ServerPlayer p, BlockPos pos, int kind) {
        if (kind == 0) {
            if (p.level().getDifficulty() == Difficulty.PEACEFUL) { say(p, "The embers will not wake in a peaceful world."); return; }
            if (battles.stream().anyMatch(b -> b.altar.equals(pos))) return;
            battles.add(new Battle(p, pos.immutable()));
            say(p, "Ember Trial: survive three waves. Stay inside the shrine.");
        } else if (kind == 1) {
            reward(p, pos, 1);
        } else {
            say(p, "The stones whisper: wake us from the seedling to the great tree.");
        }
    }

    static void glyph(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state.getValue(BlockStateProperties.LIT)) return;
        int height = 0;
        while (level.getBlockState(pos.below(height + 1)).is(Blocks.MOSSY_STONE_BRICKS) && height < 4) height++;
        List<BlockPos> stones = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-14, -5, -14), pos.offset(14, 5, 14)))
            if (level.getBlockState(q).is(ZeroPoint.GLYPH.get())) stones.add(q.immutable());
        long lit = stones.stream().filter(q -> level.getBlockState(q).getValue(BlockStateProperties.LIT)).count();
        if (height == lit + 1) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, true), 3);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2f, 0.7f + 0.2f * lit);
            if (height == 4) {
                BlockPos altar = null;
                for (BlockPos q : BlockPos.betweenClosed(pos.offset(-14, -6, -14), pos.offset(14, 3, 14)))
                    if (level.getBlockState(q).is(ZeroPoint.GENESIS_ALTAR.get())) altar = q.immutable();
                reward(p, altar != null ? altar : pos, 2);
                reset(level, stones);
            }
        } else {
            reset(level, stones);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1f, 1f);
            say(p, "The light fades. Wrong order.");
        }
    }

    private static void reset(ServerLevel level, List<BlockPos> stones) {
        for (BlockPos q : stones)
            level.setBlock(q, level.getBlockState(q).setValue(BlockStateProperties.LIT, false), 3);
    }

    private static void reward(ServerPlayer p, BlockPos altar, int kind) {
        ServerLevel level = p.serverLevel();
        var shard = kind == 0 ? ZeroPoint.EMBER.get() : kind == 1 ? ZeroPoint.TIDE.get() : ZeroPoint.VERDANT.get();
        double x = altar.getX() + 0.5, y = altar.getY() + 1.6, z = altar.getZ() + 0.5;
        if (p.getInventory().contains(new ItemStack(shard))) { say(p, "You already carry this shard."); return; }
        ItemEntity item = new ItemEntity(level, x, y, z, new ItemStack(shard));
        item.setNoGravity(true);
        item.setDeltaMovement(0, 0, 0);
        item.setGlowingTag(true);
        item.setUnlimitedLifetime();
        item.setTarget(p.getUUID());
        level.addFreshEntity(item);
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 120, 0.3, 0.6, 0.3, 0.2);
        level.playSound(null, altar, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.6f, 1.6f);
        CompoundTag root = p.getPersistentData();
        CompoundTag saved = root.getCompound(Player.PERSISTED_NBT_TAG);
        saved.putBoolean("zpShard" + kind, true);
        root.put(Player.PERSISTED_NBT_TAG, saved);
        say(p, "A shard of the ancient power answers you.");
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        battles.removeIf(b -> b.level.getServer() != level.getServer() || (b.level == level && step(b)));
    }

    private static boolean step(Battle b) {
        BlockPos a = b.altar;
        if (!b.player.isAlive() || b.player.hasDisconnected() || b.player.level() != b.level
                || b.player.distanceToSqr(a.getX(), a.getY(), a.getZ()) > 30 * 30) {
            b.mobs.forEach(Mob::discard);
            say(b.player, "The Ember Trial has ended. Touch the altar to try again.");
            return true;
        }
        if (b.level.getGameTime() % 20 != 0) return false;
        if (b.mobs.stream().anyMatch(Mob::isAlive)) return false;
        b.mobs.clear();
        if (b.wave == 3) { reward(b.player, a, 0); return true; }
        EntityType<? extends Mob> type = b.wave == 0 ? EntityType.HUSK : b.wave == 1 ? EntityType.SPIDER : EntityType.BLAZE;
        int count = b.wave == 2 ? 3 : 4;
        for (int i = 0; i < count; i++) {
            double q = Math.PI * 2 * i / count;
            BlockPos at = a.offset((int) Math.round(Math.cos(q) * 7), 0, (int) Math.round(Math.sin(q) * 7));
            Mob mob = type.spawn(b.level, at, MobSpawnType.EVENT);
            if (mob == null) continue;
            mob.setPersistenceRequired();
            mob.setTarget(b.player);
            b.mobs.add(mob);
            b.level.sendParticles(ParticleTypes.FLAME, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 25, 0.3, 0.6, 0.3, 0.03);
        }
        b.wave++;
        say(b.player, "Wave " + b.wave + " of 3");
        return false;
    }
}
