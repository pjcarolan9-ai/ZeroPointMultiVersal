package com.zeropoint;

import net.minecraft.network.chat.Component;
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
        if (!stack.getOrCreateTag().contains("tx")) {
            stack.getOrCreateTag().putInt("tx", site.x);
            stack.getOrCreateTag().putInt("tz", site.z);
        }
        if (!(holder instanceof Player player)) return;
        if (!selected && player.getOffhandItem() != stack) return;
        double dist = Math.hypot(site.x - holder.getX(), site.z - holder.getZ());
        player.displayClientMessage(Component.literal(dist < 40 ? "The compass trembles. You have arrived."
                : "The ancient door: " + (int) dist + " blocks"), true);
        if (dist < 160 && holder.tickCount % (dist < 70 ? 20 : 60) == 0)
            level.playSound(null, holder.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                    1f, (float) (1.6 - dist / 200));
    }
}
