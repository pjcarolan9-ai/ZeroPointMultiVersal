package com.zeropoint;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Waking the Great Gate, and keeping the opened portal alive for nearby players. */
@Mod.EventBusSubscriber(modid = ZeroPoint.ID)
public class Gate {
    public static final int LENGTH = 200;
    private static int age = -1;
    private static ServerLevel waking;

    static Vec3 centre(AncientSite site) { return new Vec3(site.x + 0.5, site.y + 28.5, site.z + 0.5); }

    /** True if the player is aiming a scepter into the sleeping ring from close enough. */
    static boolean tryWake(ServerPlayer p) {
        if (p.level().dimension() != Level.OVERWORLD) return false;
        AncientSite site = AncientSite.get(p.serverLevel());
        if (!site.built || site.active) return false;
        if (age >= 0 && waking.getServer() == p.getServer()) return true;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), c = centre(site);
        if (Math.abs(look.z) < 0.05) return false;
        double d = (c.z - eye.z) / look.z;
        if (d < 0 || d > 70 || eye.add(look.scale(d)).distanceTo(c) > 20) return false;
        age = 0;
        waking = p.serverLevel();
        Net.fx(waking, 3, p.position().add(0, 1.2, 0), c);
        return true;
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.BLOCKS, 4f, pitch);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || level.players().isEmpty()) return;
        AncientSite site = AncientSite.get(level);
        Vec3 c = centre(site);
        if (waking == level && age >= 0) {
            age++;
            if (age == 10 || age == 30 || age == 50) sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f + age / 60f);
            if (age == 60) sound(level, c, SoundEvents.WARDEN_SONIC_CHARGE, 0.6f);
            if (age == 100) sound(level, c, SoundEvents.BEACON_ACTIVATE, 0.5f);
            if (age > 90 && age % 4 == 0)
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z + 3, 40, 9, 9, 0.5, 0.05);
            if (age == 160) {
                sound(level, c, SoundEvents.END_PORTAL_SPAWN, 0.7f);
                level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z + 4, 6, 6, 6, 0, 0);
            }
            if (age >= LENGTH) {
                age = -1;
                site.active = true;
                site.setDirty();
                for (ServerPlayer p : level.players())
                    p.displayClientMessage(Component.literal("The Great Gate is awake."), false);
            }
        }
        if (!site.active || level.getGameTime() % 10 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceTo(c) > 220) continue;
            Net.fxTo(p, 4, c, c);
            if (Math.abs(p.getZ() - c.z) < 2 && p.position().add(0, 1, 0).distanceTo(c) < 17.5)
                p.displayClientMessage(Component.literal("The far side is still taking shape..."), true);
        }
    }
}
