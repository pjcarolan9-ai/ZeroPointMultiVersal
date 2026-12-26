package com.zeropoint.client;

import com.zeropoint.ZeroPoint;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "zeropoint", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ZeroPoint.FORGE_ENTITY.get(), ForgeRenderer::new);
    }

    @SubscribeEvent
    public static void sky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(new ResourceLocation(ZeroPoint.ID, "zero_point"), new ZeroSky());
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ZeroPoint.COMPASS.get(),
                new ResourceLocation(ZeroPoint.ID, "angle"), (stack, level, entity, seed) -> {
                    Entity holder = entity != null ? entity : stack.getEntityRepresentation();
                    CompoundTag tag = stack.getTag();
                    if (holder == null || tag == null || !tag.contains("tx")) return 0;
                    double dx = tag.getInt("tx") - holder.getX(), dz = tag.getInt("tz") - holder.getZ();
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    return Mth.positiveModulo((yaw - holder.getYRot()) / 360f, 1f);
                }));
    }
}
