package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The three crystal powers. "strong" is true when cast through a scepter. */
public class Powers {
    public static final String[] NAMES = {"Ember Blast", "Rift Step", "Genesis Bridge"};

    static Vec3 hand(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
        return p.getEyePosition().add(look.scale(0.8)).add(right.scale(0.35)).add(0, -0.25, 0);
    }

    static void cast(ServerPlayer p, int kind, boolean strong) {
        if (kind == 0) blast(p, strong);
        else if (kind == 1) rift(p, strong);
        else genesis(p, strong);
    }

    private static boolean target(LivingEntity e) {
        return e.isAlive() && !(e instanceof Player) && !(e instanceof ArmorStand);
    }

    private static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** A bolt that stops at the first creature or wall and bursts, without breaking blocks. */
    private static void blast(ServerPlayer p, boolean strong) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 end = p.pick(strong ? 40 : 24, 0, false).getLocation();
        double length = end.distanceTo(eye);
        for (double d = 1; d < length; d += 0.5) {
            Vec3 at = eye.add(look.scale(d));
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(0.6), Powers::target).isEmpty()) {
                end = at;
                break;
            }
        }
        float damage = strong ? 12 : 7;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(end, end).inflate(2.5), Powers::target)) {
            e.hurt(level.damageSources().indirectMagic(p, p), damage);
            e.setSecondsOnFire(4);
            e.knockback(0.8, p.getX() - e.getX(), p.getZ() - e.getZ());
        }
        level.sendParticles(ParticleTypes.EXPLOSION, end.x, end.y, end.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLAME, end.x, end.y, end.z, 60, 0.2, 0.2, 0.2, 0.18);
        level.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 12, 0.4, 0.4, 0.4, 0);
        Net.fx(level, 0, hand(p), end);
        sound(p, p.position(), SoundEvents.BLAZE_SHOOT, 1f, 0.6f);
        sound(p, end, SoundEvents.GENERIC_EXPLODE, 0.7f, 1.4f);
    }

    /** Step through space. Sneaking instead reveals nearby creatures. */
    private static void rift(ServerPlayer p, boolean strong) {
        ServerLevel level = p.serverLevel();
        if (p.isShiftKeyDown()) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                    p.getBoundingBox().inflate(strong ? 48 : 24), Powers::target))
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, strong ? 240 : 140));
            level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 120, 0.2, 0.2, 0.2, 0.5);
            sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1f, 1.6f);
            return;
        }
        Vec3 from = p.position(), eye = p.getEyePosition(), look = p.getLookAngle();
        double reach = p.pick(strong ? 24 : 12, 0, false).getLocation().distanceTo(eye);
        for (double d = reach; d > 1.5; d -= 0.5) {
            Vec3 to = eye.add(look.scale(d)).add(0, -p.getEyeHeight(), 0);
            if (!level.noCollision(p, p.getBoundingBox().move(to.subtract(from)))) continue;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1, from.z, 80, 0.3, 0.6, 0.3, 0.1);
            Net.fx(level, 1, from.add(0, 1, 0), to.add(0, 1, 0));
            p.teleportTo(to.x, to.y, to.z);
            p.resetFallDistance();
            level.sendParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 80, 0.3, 0.6, 0.3, 0.6);
            sound(p, to, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.3f);
            return;
        }
    }

    /** A temporary platform underfoot when falling or looking down, otherwise where you aim. Sneaking restores health. */
    private static void genesis(ServerPlayer p, boolean strong) {
        ServerLevel level = p.serverLevel();
        if (p.isShiftKeyDown()) {
            p.heal(strong ? 12 : 6);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, strong ? 160 : 80, 1));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.8, 0.6, 0);
            sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 1.4f);
            return;
        }
        boolean under = p.getXRot() > 55 || p.fallDistance > 2;
        Vec3 spot = under ? p.position().add(0, -1, 0)
                : p.getEyePosition().add(p.getLookAngle().scale(strong ? 7 : 5)).add(0, -1.5, 0);
        int r = strong ? 3 : 2;
        BlockPos centre = BlockPos.containing(spot);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockPos q = centre.offset(x, 0, z);
            if (x * x + z * z <= r * r + 1 && level.getBlockState(q).isAir())
                level.setBlock(q, ZeroPoint.GENESIS_LIGHT.get().defaultBlockState(), 3);
        }
        if (under) p.resetFallDistance();
        Net.fx(level, 2, hand(p), Vec3.atCenterOf(centre));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.x, spot.y + 1, spot.z, 40, r, 0.3, r, 0);
        sound(p, spot, SoundEvents.AMETHYST_BLOCK_PLACE, 2f, 0.7f);
    }
}
