package com.zeropoint;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ScepterItem extends LoreItem {
    public ScepterItem(Properties p) { super(p); }

    public static int mode(ItemStack stack) {
        return stack.getTag() == null ? 0 : Math.floorMod(stack.getTag().getInt("mode"), 3);
    }

    static void cycle(ServerPlayer p) {
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof ScepterItem)) return;
        int next = (mode(stack) + 1) % 3;
        stack.getOrCreateTag().putInt("mode", next);
        p.displayClientMessage(Component.literal(Powers.NAMES[next]), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (Gate.tryWake(sp)) {
                player.getCooldowns().addCooldown(this, 220);
            } else {
                int mode = mode(stack);
                Powers.cast(sp, mode, true);
                player.getCooldowns().addCooldown(this, mode == 0 ? 16 : mode == 1 ? 30 : 40);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
