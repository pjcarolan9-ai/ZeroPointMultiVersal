package com.zeropoint.client;

import com.zeropoint.Net;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class Keys {
    public static final KeyMapping CYCLE = new KeyMapping("key.zeropoint.cycle", GLFW.GLFW_KEY_R, "key.categories.zeropoint");

    @Mod.EventBusSubscriber(modid = "zeropoint", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Register {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) { event.register(CYCLE); }
    }

    @Mod.EventBusSubscriber(modid = "zeropoint", value = Dist.CLIENT)
    public static class Press {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) while (CYCLE.consumeClick()) Net.cycle();
        }
    }
}
