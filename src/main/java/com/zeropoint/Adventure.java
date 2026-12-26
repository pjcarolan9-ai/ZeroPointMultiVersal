package com.zeropoint;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/** Story events and the server side of the small black holes. */
@Mod.EventBusSubscriber(modid = ZeroPoint.ID)
public class Adventure {
    private static final List<Singularity> holes = new ArrayList<>();

    private static final class Singularity {
        final ServerLevel level;
        final ServerPlayer caster;
        final Vec3 at;
        int age;
        Singularity(ServerPlayer caster, Vec3 at) { this.level = caster.serverLevel(); this.caster = caster; this.at = at; }
    }

    static void singularity(ServerPlayer caster, Vec3 at) {
        holes.add(new Singularity(caster, at));
        caster.level().playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1f, 1.4f);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        holes.removeIf(h -> h.level.getServer() != level.getServer() || (h.level == level && pull(h)));
        if (level.dimension() != Level.OVERWORLD || level.players().isEmpty()) return;
        AncientSite site = AncientSite.get(level);
        if (site.built) { Shrines.tick(level, site); return; }
        for (ServerPlayer p : level.players())
            if (Math.hypot(p.getX() - site.x, p.getZ() - site.z) < 160) { site.build(level); break; }
    }

    private static boolean pull(Singularity h) {
        h.age++;
        for (LivingEntity target : h.level.getEntitiesOfClass(LivingEntity.class, new AABB(h.at, h.at).inflate(8),
                t -> !(t instanceof Player) && !(t instanceof ArmorStand) && t.isAlive())) {
            Vec3 toward = h.at.subtract(target.position().add(0, target.getBbHeight() / 2, 0));
            target.setDeltaMovement(target.getDeltaMovement().scale(0.75).add(toward.normalize().scale(0.22)));
            target.hurtMarked = true;
            if (toward.length() < 3 && h.age % 10 == 0)
                target.hurt(h.level.damageSources().indirectMagic(h.caster, h.caster), 4);
            if (h.age == 56) target.hurt(h.level.damageSources().indirectMagic(h.caster, h.caster), 10);
        }
        if (h.age == 52)
            h.level.playSound(null, h.at.x, h.at.y, h.at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1f, 1.5f);
        return h.age >= 60;
    }

    /** Introduction, compass arrival and the one-time flags, kept through death and restarts. */
    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.level().dimension() != Level.OVERWORLD) return;
        CompoundTag root = p.getPersistentData();
        CompoundTag saved = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, saved);
        ServerLevel level = p.serverLevel();

        if (!saved.getBoolean("zpIntro")) {
            int t = saved.getInt("zpTime") + 1;
            saved.putInt("zpTime", t);
            Vec3 look = p.getLookAngle();
            if (t == 60) {
                Vec3 flat = new Vec3(look.x, 0, look.z).normalize().scale(2.5);
                Vec3 at = p.position().add(flat).add(0, 1.3, 0);
                saved.putDouble("zpX", at.x); saved.putDouble("zpY", at.y); saved.putDouble("zpZ", at.z);
                title(p, "Something stirs...", "A forgotten light gathers before you");
                level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 0.7f);
            }
            double x = saved.getDouble("zpX"), y = saved.getDouble("zpY"), z = saved.getDouble("zpZ");
            if (t > 60 && t < 140) for (int i = 0; i < 4; i++) {
                double q = t * 0.3 + i * Math.PI / 2, r = 1.8 * (140 - t) / 80.0;
                level.sendParticles(ParticleTypes.END_ROD, x + Math.cos(q) * r, y + (i - 1.5) * 0.25, z + Math.sin(q) * r,
                        1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.ENCHANT, x, y + 0.5, z, 3, 0.5, 0.5, 0.5, 0.4);
            }
            if (t == 140) {
                ItemEntity item = new ItemEntity(level, x, y, z, new ItemStack(ZeroPoint.COMPASS.get()));
                item.setDeltaMovement(Vec3.ZERO);
                item.setNoGravity(true);
                item.setGlowingTag(true);
                item.setUnlimitedLifetime();
                item.setTarget(p.getUUID());
                level.addFreshEntity(item);
                level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
                level.playSound(null, item.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.5f, 1.4f);
                title(p, "The Magical Compass", "Take it. It knows the way.");
                saved.putBoolean("zpIntro", true);
            }
        }

        if (!saved.getBoolean("zpArrived") && p.tickCount % 20 == 0) {
            AncientSite site = AncientSite.get(level);
            if (site.built && Math.hypot(p.getX() - site.x, p.getZ() - site.z) < 52) {
                saved.putBoolean("zpArrived", true);
                title(p, "The Sleeping Gate", "Three lost lights may wake it");
                level.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1f, 0.5f);
                level.sendParticles(ParticleTypes.END_ROD, site.x + 0.5, site.y + 28, site.z + 0.5, 300, 7, 7, 1, 0.05);
            }
        }
    }

    private static void title(ServerPlayer p, String big, String small) {
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(small)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(big)));
    }
}
