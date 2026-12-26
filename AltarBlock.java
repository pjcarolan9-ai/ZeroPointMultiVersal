package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The heart of a sanctum: gives the essence that is forged into a shard. kind: 0 ember, 1 rift, 2 genesis. */
public class AltarBlock extends Block {
    private final int kind;

    public AltarBlock(Properties p, int kind) { super(p); this.kind = kind; }

    static boolean claimed(ServerPlayer p, int kind) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("zpShard" + kind);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p) give(p, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void give(ServerPlayer p, BlockPos pos) {
        Item essence = kind == 0 ? ZeroPoint.EMBER_ESSENCE.get() : kind == 1 ? ZeroPoint.RIFT_ESSENCE.get()
                : ZeroPoint.GENESIS_ESSENCE.get();
        if (p.getInventory().contains(new ItemStack(essence))) {
            p.displayClientMessage(Component.literal("You already carry this essence."), true);
            return;
        }
        if (!p.getInventory().add(new ItemStack(essence))) p.drop(new ItemStack(essence), false);
        CompoundTag root = p.getPersistentData();
        CompoundTag saved = root.getCompound(Player.PERSISTED_NBT_TAG);
        saved.putBoolean("zpShard" + kind, true);
        root.put(Player.PERSISTED_NBT_TAG, saved);
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5,
                80, 0.3, 0.5, 0.3, 0.15);
        p.level().playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.6f, 1.6f);
        p.displayClientMessage(Component.literal("The essence is yours. Shape it on the Arcane Forge."), false);
    }
}
