package com.zeropoint;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A lone shard already holds its power, with a shorter reach and a longer wait than the scepter. */
public class CrystalItem extends LoreItem {
    private final int kind;

    public CrystalItem(Properties p, int kind) { super(p); this.kind = kind; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            Powers.cast(sp, kind, false);
            player.getCooldowns().addCooldown(this, kind == 0 ? 40 : kind == 1 ? 80 : 100);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
