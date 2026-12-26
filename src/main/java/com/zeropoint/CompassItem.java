package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CompassItem extends LoreItem {
    public CompassItem(Properties p) { super(p); }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!(level instanceof ServerLevel server) || holder.tickCount % 10 != 0) return;
        if (level.dimension() != Level.OVERWORLD) return;
        AncientSite site = AncientSite.get(server);
        if (!(holder instanceof ServerPlayer player)) return;
        int tx = site.x, tz = site.z;
        String goal = "The ancient door";
        if (player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("zpArrived")) {
            double best = Double.MAX_VALUE;
            String[] names = {"Ember Caldera", "Shattered Observatory", "World Tree"};
            for (int kind = 0; kind < 3; kind++) {
                if (AltarBlock.claimed(player, kind)) continue;
                BlockPos p = Shrines.place(site, kind);
                double d = Math.hypot(p.getX() - holder.getX(), p.getZ() - holder.getZ());
                if (d < best) { best = d; tx = p.getX(); tz = p.getZ(); goal = names[kind]; }
            }
        }
        stack.getOrCreateTag().putInt("tx", tx);
        stack.getOrCreateTag().putInt("tz", tz);
        if (!selected && player.getOffhandItem() != stack) return;
        double dist = Math.hypot(tx - holder.getX(), tz - holder.getZ());
        player.displayClientMessage(Component.literal(dist < 48 ? "The compass trembles. You have arrived."
                : goal + ": " + (int) dist + " blocks"), true);
        if (dist < 160 && holder.tickCount % (dist < 70 ? 20 : 60) == 0)
            level.playSound(null, holder.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                    1f, (float) (1.6 - dist / 200));
    }
}
