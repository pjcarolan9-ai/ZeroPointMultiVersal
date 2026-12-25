package com.zeropoint;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class UltimateScepter extends LoreItem {
    public UltimateScepter(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            Vec3 look = sp.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
            Vec3 at = sp.position().add(flat.normalize().scale(38)).add(0, 17, 0);
            Net.cast(sp, at);
            player.getCooldowns().addCooldown(this, 20 * 40);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
