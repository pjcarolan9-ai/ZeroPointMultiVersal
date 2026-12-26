package com.zeropoint;

import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** "/zeropoint rewrite" previews the finale until the story can trigger it. */
@Mod.EventBusSubscriber(modid = ZeroPoint.ID)
public class TestCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("zeropoint").requires(src -> src.hasPermission(2))
                .then(Commands.literal("shrines").executes(context -> {
                    AncientSite site = AncientSite.get(context.getSource().getLevel());
                    String[] names = {"Ember", "Rift", "Genesis"};
                    for (int k = 0; k < 3; k++) {
                        String line = names[k] + " Shrine: x " + Shrines.place(site, k).getX() + ", z " + Shrines.place(site, k).getZ();
                        context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(line), false);
                    }
                    return 1;
                }))
                .then(Commands.literal("universe").executes(context -> {
                    Universe.enter(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("rewrite").executes(context -> {
                    ServerPlayer p = context.getSource().getPlayerOrException();
                    Vec3 look = p.getLookAngle();
                    Vec3 flat = new Vec3(look.x, 0, look.z);
                    if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
                    Net.cast(p, p.position().add(flat.normalize().scale(38)).add(0, 17, 0));
                    return 1;
                })));
    }
}
