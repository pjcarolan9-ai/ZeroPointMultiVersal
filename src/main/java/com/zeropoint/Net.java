package com.zeropoint;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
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
    }

    static void cast(ServerPlayer p, Vec3 at) {
        CHANNEL.send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(
                p.getX(), p.getY(), p.getZ(), 160, p.level().dimension())), new Event(at.x, at.y, at.z));
    }

    record Event(double x, double y, double z) {
        void write(FriendlyByteBuf b) { b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); }
        static Event read(FriendlyByteBuf b) { return new Event(b.readDouble(), b.readDouble(), b.readDouble()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.zeropoint.client.Rewrite.start(new Vec3(x, y, z))));
            ctx.get().setPacketHandled(true);
        }
    }
}
