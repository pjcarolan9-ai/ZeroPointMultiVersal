package com.zeropoint;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class UltimateScepter extends ScepterItem {
    public UltimateScepter(Properties p) { super(p); }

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
