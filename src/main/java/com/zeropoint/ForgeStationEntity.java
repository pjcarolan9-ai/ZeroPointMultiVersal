package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Slot 0 holds the scepter, slots 1-3 the ember, rift and genesis shards. */
public class ForgeStationEntity extends BlockEntity {
    public static final int FORGE_TIME = 140;
    public final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    public int progress;

    public ForgeStationEntity(BlockPos pos, BlockState state) { super(ZeroPoint.FORGE_ENTITY.get(), pos, state); }

    private static Item wanted(int slot) {
        return switch (slot) {
            case 0 -> ZeroPoint.BARE.get();
            case 1 -> ZeroPoint.EMBER.get();
            case 2 -> ZeroPoint.TIDE.get();
            default -> ZeroPoint.VERDANT.get();
        };
    }

    void interact(Player player, InteractionHand hand) {
        if (progress > 0) return;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {                                   // take back the finished or last placed item
            for (int i = 3; i >= 0; i--) if (!items.get(i).isEmpty()) {
                player.setItemInHand(hand, items.get(i).copy());
                items.set(i, ItemStack.EMPTY);
                sync();
                return;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (!held.is(wanted(i)) || !items.get(i).isEmpty()) continue;
            if (i == 0 && items.stream().anyMatch(s -> s.is(ZeroPoint.FORGED.get()))) return;
            items.set(i, held.split(1));
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.8f + i * 0.2f);
            if (items.stream().noneMatch(ItemStack::isEmpty)) progress = 1;
            sync();
            return;
        }
        if (items.get(0).is(ZeroPoint.FORGED.get()))
            player.displayClientMessage(Component.literal("Take the finished Scepter with an empty hand."), true);
        else player.displayClientMessage(Component.literal("The forge needs a Bare Scepter and the Ember, Rift and Genesis Shards."), true);
    }

    static void tick(Level level, BlockPos pos, BlockState state, ForgeStationEntity forge) {
        if (forge.progress == 0) return;
        forge.progress++;                                       // both sides count, for a smooth animation
        if (!(level instanceof ServerLevel server)) return;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.8, z = pos.getZ() + 0.5;
        int t = forge.progress;
        if (t % 20 == 0) forge.sound(SoundEvents.BEACON_AMBIENT, 1.5f, 0.6f + t / 120f);
        if (t % 2 == 0) {
            double q = t * 0.25, r = 2.2 * (1 - t / (double) FORGE_TIME) + 0.2;
            for (int i = 0; i < 3; i++)
                server.sendParticles(ParticleTypes.END_ROD, x + Math.cos(q + i * 2.094) * r, y - 0.6 + t / 120.0,
                        z + Math.sin(q + i * 2.094) * r, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.ENCHANT, x, y + 0.6, z, 6, 0.4, 0.4, 0.4, 1);
        }
        if (t >= FORGE_TIME) {
            forge.items.clear();
            forge.items.set(0, new ItemStack(ZeroPoint.FORGED.get()));
            forge.progress = 0;
            server.sendParticles(ParticleTypes.FLASH, x, y, z, 2, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.END_ROD, x, y, z, 150, 0.2, 0.2, 0.2, 0.35);
            forge.sound(SoundEvents.END_PORTAL_SPAWN, 0.8f, 1.5f);
            forge.sync();
        }
    }

    private void sound(SoundEvent s, float volume, float pitch) {
        level.playSound(null, worldPosition, s, SoundSource.BLOCKS, volume, pitch);
    }

    private void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        progress = tag.getInt("progress");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("progress", progress);
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
