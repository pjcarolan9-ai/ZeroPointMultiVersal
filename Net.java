package com.zeropoint;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ZeroPoint.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    static void register() {
        CHANNEL.registerMessage(0, Event.class, Event::write, Event::read, Event::handle);
        CHANNEL.registerMessage(1, Fx.class, Fx::write, Fx::read, Fx::handle);
        CHANNEL.registerMessage(2, Cycle.class, (m, b) -> {}, b -> new Cycle(), Cycle::handle);
    }

    static void cast(ServerPlayer p, Vec3 at) { send(p, new Event(false, at.x, at.y, at.z)); }

    static void mini(ServerPlayer p, Vec3 at) { send(p, new Event(true, at.x, at.y, at.z)); }

    private static void send(ServerPlayer p, Event event) {
        CHANNEL.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(
                p.getX(), p.getY(), p.getZ(), 160, p.level().dimension())), event);
    }

    public static void cycle() { CHANNEL.sendToServer(new Cycle()); }

    static void fx(ServerLevel level, int type, Vec3 a, Vec3 b) {
        CHANNEL.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(
                a.x, a.y, a.z, 220, level.dimension())), new Fx(type, a, b));
    }

    static void fxTo(ServerPlayer p, int type, Vec3 a, Vec3 b) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Fx(type, a, b));
    }

    record Fx(int type, Vec3 a, Vec3 b) {
        void write(FriendlyByteBuf buf) {
            buf.writeInt(type);
            for (Vec3 v : new Vec3[]{a, b}) { buf.writeDouble(v.x); buf.writeDouble(v.y); buf.writeDouble(v.z); }
        }
        static Fx read(FriendlyByteBuf buf) {
            return new Fx(buf.readInt(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.zeropoint.client.Spells.receive(type, a, b)));
            ctx.get().setPacketHandled(true);
        }
    }

    record Cycle() {
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                if (sender != null) ScepterItem.cycle(sender);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    record Event(boolean small, double x, double y, double z) {
        void write(FriendlyByteBuf b) { b.writeBoolean(small); b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); }
        static Event read(FriendlyByteBuf b) { return new Event(b.readBoolean(), b.readDouble(), b.readDouble(), b.readDouble()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> {
                if (small) com.zeropoint.client.Mini.add(new Vec3(x, y, z));
                else com.zeropoint.client.Rewrite.start(new Vec3(x, y, z));
            }));
            ctx.get().setPacketHandled(true);
        }
    }
}
