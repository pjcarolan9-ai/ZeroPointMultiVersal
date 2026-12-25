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
            if (!sp.isCreative() || !sp.isShiftKeyDown()) {
                Vec3 hit = sp.pick(28, 0, false).getLocation();
                Vec3 spot = hit.subtract(sp.getLookAngle().scale(1.6));
                Adventure.singularity(sp, spot);
                Net.mini(sp, spot);
                player.getCooldowns().addCooldown(this, 20 * 4);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }
            Vec3 look = sp.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
            Vec3 at = sp.position().add(flat.normalize().scale(38)).add(0, 17, 0);
            Net.cast(sp, at);
            player.getCooldowns().addCooldown(this, 20 * 40);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Wisps of light drifting off the crystals while the scepter is held. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity holder, int slot, boolean selected) {
        if (!level.isClientSide || !selected || holder.tickCount % 4 != 0) return;
        Vec3 look = holder.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
        Vec3 p = holder.getEyePosition().add(look.scale(0.9)).add(side.scale(0.55)).add(0, 0.05, 0);
        level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                p.x + (level.random.nextDouble() - 0.5) * 0.3, p.y, p.z + (level.random.nextDouble() - 0.5) * 0.3,
                0, 0.012, 0);
    }
}
